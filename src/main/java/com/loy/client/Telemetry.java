package com.loy.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ServerInfo;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Необязательная онлайн-статистика. Работает только если задан адрес (TelemetryConfig.ENDPOINT),
 * игрок явно разрешил и не выключил в настройках. Отправляет: ник, адрес сервера, версию мода,
 * версию Minecraft и случайный ID установки.
 */
public final class Telemetry {
    private Telemetry() {}

    private static volatile String nick = "";
    private static volatile String server = "menu";
    private static HttpClient http;
    private static String base = "";
    private static volatile Set<String> mates = new HashSet<>();

    public static boolean available() { return !TelemetryConfig.ENDPOINT.isBlank(); }

    public static boolean active() {
        return available() && LoyConfig.telemetryAsked() && LoyConfig.STATS.on() && !nick.isEmpty();
    }

    public static void start() {
        if (!available()) return;
        base = TelemetryConfig.ENDPOINT.trim();
        while (base.endsWith("/")) base = base.substring(0, base.length() - 1);
        http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
        ScheduledExecutorService exec = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "3loy-stats");
            t.setDaemon(true);
            return t;
        });
        exec.scheduleWithFixedDelay(Telemetry::hello, 6, 20, TimeUnit.SECONDS);
    }

    /** Запоминает ник и где игрок сейчас; вызывается из основного потока игры. */
    public static void tick(MinecraftClient mc) {
        if (!available()) return;
        if (mc.getSession() != null) nick = mc.getSession().getUsername();
        ServerInfo si = mc.getCurrentServerEntry();
        server = si != null ? si.address : (mc.world != null ? "singleplayer" : "menu");
    }

    private static String esc(String s) {
        StringBuilder sb = new StringBuilder();
        for (char c : s.toCharArray()) {
            if (c == '"' || c == '\\') sb.append('\\').append(c);
            else if (c < 0x20) sb.append(' ');
            else sb.append(c);
        }
        return sb.toString();
    }

    private static String post(String path, String json) {
        try {
            HttpRequest req = HttpRequest.newBuilder(URI.create(base + path))
                    .timeout(Duration.ofSeconds(5))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json))
                    .build();
            return http.send(req, HttpResponse.BodyHandlers.ofString()).body();
        } catch (Throwable ignored) {
            return null; // нет связи с сервером статистики: молча пропускаем
        }
    }

    private static void hello() {
        if (!active()) return;
        String body = post("/api/hello", "{\"id\":\"" + esc(LoyConfig.installId()) + "\",\"nick\":\"" + esc(nick)
                + "\",\"server\":\"" + esc(server) + "\",\"ver\":\"" + LoyClient.VERSION + "\",\"mc\":\"1.21.11\"}");
        if (body == null) return;
        try {
            JsonObject o = JsonParser.parseString(body).getAsJsonObject();
            Set<String> set = new HashSet<>();
            if (o.has("mates") && o.get("mates").isJsonArray()) {
                for (JsonElement e : o.getAsJsonArray("mates")) set.add(e.getAsString().toLowerCase(Locale.ROOT));
            }
            mates = set;
        } catch (Throwable ignored) { }
    }

    /**
     * Играет ли этот игрок с модом. Принимает отображаемое имя (из списка Tab или над головой):
     * ищет в нём ник целиком, поэтому префиксы вроде [VIP] не мешают. Работает только если ты сам участвуешь в статистике.
     */
    public static boolean isMate(String displayText) {
        if (!active() || displayText == null) return false;
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("[A-Za-z0-9_]{3,16}").matcher(displayText);
        String self = nick.toLowerCase(Locale.ROOT);
        Set<String> set = mates;
        while (m.find()) {
            String w = m.group().toLowerCase(Locale.ROOT);
            if (w.equals(self) || set.contains(w)) return true;
        }
        return false;
    }

    /** При выходе из игры сразу убираем себя из списка онлайна. */
    public static void bye() {
        if (!active()) return;
        post("/api/bye", "{\"id\":\"" + esc(LoyConfig.installId()) + "\"}");
    }
}
