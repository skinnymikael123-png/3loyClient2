package com.loy.client;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public final class LoyConfig {
    private LoyConfig() {}

    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("3loyclient.properties");

    public static boolean showHud = true;
    public static boolean textShadow = true;

    public static void load() {
        if (!Files.exists(FILE)) return;
        Properties p = new Properties();
        try (Reader r = Files.newBufferedReader(FILE)) {
            p.load(r);
        } catch (IOException e) {
            return;
        }
        showHud = Boolean.parseBoolean(p.getProperty("showHud", "true"));
        textShadow = Boolean.parseBoolean(p.getProperty("textShadow", "true"));
        for (LoyModule m : LoyModule.ALL) {
            if (m.implemented) m.enabled = Boolean.parseBoolean(p.getProperty("mod." + m.id, String.valueOf(m.enabled)));
        }
    }

    public static void save() {
        Properties p = new Properties();
        p.setProperty("showHud", String.valueOf(showHud));
        p.setProperty("textShadow", String.valueOf(textShadow));
        for (LoyModule m : LoyModule.ALL) p.setProperty("mod." + m.id, String.valueOf(m.enabled));
        try (Writer w = Files.newBufferedWriter(FILE)) {
            p.store(w, "3loyClient config");
        } catch (IOException ignored) {}
    }
}
