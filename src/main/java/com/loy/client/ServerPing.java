package com.loy.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import javax.naming.directory.Attribute;
import javax.naming.directory.Attributes;
import javax.naming.directory.DirContext;
import javax.naming.directory.InitialDirContext;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Hashtable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Опрашивает сервер по протоколу Server List Ping в фоновых потоках. */
public final class ServerPing {
    private ServerPing() {}

    public static final class Status {
        public volatile int state;       // 0 — идёт опрос, 1 — онлайн, 2 — недоступен
        public volatile String motd = "";
        public volatile String version = "";
        public volatile int online, max, ping = -1;
    }

    private static final ExecutorService POOL = Executors.newFixedThreadPool(4, r -> {
        Thread t = new Thread(r, "3loy-ping");
        t.setDaemon(true);
        return t;
    });

    public static Status start(String address) {
        Status st = new Status();
        POOL.submit(() -> {
            try {
                run(address, st);
            } catch (Throwable e) {
                st.state = 2;
            }
        });
        return st;
    }

    private static void run(String address, Status st) throws IOException {
        String host = address.trim();
        int port = 25565;
        boolean explicit = false;
        int idx = host.lastIndexOf(':');
        if (idx > 0 && host.indexOf(':') == idx) {
            try {
                port = Integer.parseInt(host.substring(idx + 1));
                host = host.substring(0, idx);
                explicit = true;
            } catch (NumberFormatException ignored) { }
        }
        String connectHost = host;
        int connectPort = port;
        if (!explicit) {
            String[] srv = srv(host);
            if (srv != null) { connectHost = srv[0]; connectPort = Integer.parseInt(srv[1]); }
        }

        try (Socket s = new Socket()) {
            s.connect(new InetSocketAddress(connectHost, connectPort), 4000);
            s.setSoTimeout(4000);
            DataOutputStream out = new DataOutputStream(s.getOutputStream());
            DataInputStream in = new DataInputStream(s.getInputStream());

            ByteArrayOutputStream hb = new ByteArrayOutputStream();
            DataOutputStream h = new DataOutputStream(hb);
            writeVarInt(h, 0);
            writeVarInt(h, 767);
            writeString(h, host);
            h.writeShort(port);
            writeVarInt(h, 1);
            writeVarInt(out, hb.size());
            out.write(hb.toByteArray());
            writeVarInt(out, 1);
            writeVarInt(out, 0);
            out.flush();

            readVarInt(in);
            int id = readVarInt(in);
            if (id != 0) throw new IOException("bad packet");
            int len = readVarInt(in);
            if (len <= 0 || len > (1 << 21)) throw new IOException("bad length");
            byte[] buf = new byte[len];
            in.readFully(buf);
            parse(new String(buf, StandardCharsets.UTF_8), st);
            st.state = 1;

            try {
                long t0 = System.nanoTime();
                writeVarInt(out, 9);
                writeVarInt(out, 1);
                out.writeLong(t0);
                out.flush();
                readVarInt(in);
                readVarInt(in);
                in.readLong();
                st.ping = (int) Math.max(1, (System.nanoTime() - t0) / 1_000_000L);
            } catch (IOException ignored) { }
        }
    }

    private static void parse(String json, Status st) {
        JsonObject o = JsonParser.parseString(json).getAsJsonObject();
        if (o.has("players") && o.get("players").isJsonObject()) {
            JsonObject p = o.getAsJsonObject("players");
            if (p.has("online")) st.online = p.get("online").getAsInt();
            if (p.has("max")) st.max = p.get("max").getAsInt();
        }
        if (o.has("version") && o.get("version").isJsonObject()) {
            JsonObject v = o.getAsJsonObject("version");
            if (v.has("name")) st.version = v.get("name").getAsString();
        }
        String motd = text(o.get("description"));
        st.motd = motd.replaceAll("\u00a7.", "").replace('\n', ' ').replaceAll("\\s+", " ").trim();
    }

    private static String text(JsonElement e) {
        if (e == null || e.isJsonNull()) return "";
        if (e.isJsonPrimitive()) return e.getAsString();
        StringBuilder sb = new StringBuilder();
        if (e.isJsonObject()) {
            JsonObject o = e.getAsJsonObject();
            if (o.has("text")) sb.append(text(o.get("text")));
            if (o.has("extra") && o.get("extra").isJsonArray()) {
                for (JsonElement x : o.getAsJsonArray("extra")) sb.append(text(x));
            }
        } else if (e.isJsonArray()) {
            for (JsonElement x : e.getAsJsonArray()) sb.append(text(x));
        }
        return sb.toString();
    }

    private static String[] srv(String host) {
        try {
            Hashtable<String, String> env = new Hashtable<>();
            env.put("java.naming.factory.initial", "com.sun.jndi.dns.DnsContextFactory");
            env.put("java.naming.provider.url", "dns:");
            env.put("com.sun.jndi.dns.timeout.retries", "1");
            DirContext ctx = new InitialDirContext(env);
            Attributes attrs = ctx.getAttributes("_minecraft._tcp." + host, new String[]{"SRV"});
            Attribute a = attrs.get("srv");
            if (a != null && a.size() > 0) {
                String[] parts = a.get(0).toString().split(" ");
                String target = parts[3];
                if (target.endsWith(".")) target = target.substring(0, target.length() - 1);
                return new String[]{target, parts[2]};
            }
        } catch (Throwable ignored) { }
        return null;
    }

    private static void writeVarInt(DataOutputStream out, int v) throws IOException {
        while ((v & ~0x7F) != 0) {
            out.writeByte((v & 0x7F) | 0x80);
            v >>>= 7;
        }
        out.writeByte(v);
    }

    private static int readVarInt(DataInputStream in) throws IOException {
        int r = 0, shift = 0, b;
        do {
            b = in.readUnsignedByte();
            r |= (b & 0x7F) << shift;
            shift += 7;
            if (shift > 35) throw new IOException("VarInt too big");
        } while ((b & 0x80) != 0);
        return r;
    }

    private static void writeString(DataOutputStream out, String s) throws IOException {
        byte[] b = s.getBytes(StandardCharsets.UTF_8);
        writeVarInt(out, b.length);
        out.write(b);
    }
}
