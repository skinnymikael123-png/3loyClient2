package com.loy.client;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Properties;
import java.util.UUID;

public final class LoyConfig {
    private LoyConfig() {}

    public static int accent = 0;

    public static final Setting SHOW_HUD = Setting.toggle("showHud", "Показывать HUD", true);
    public static final Setting SHADOW = Setting.toggle("shadow", "Тень у текста", true);
    public static final Setting HUD_BG = Setting.toggle("hudBg", "Фон у HUD", true);
    public static final Setting HUD_OPACITY = Setting.slider("hudOpacity", "Прозрачность HUD", 20f, 100f, 5f, 70f);
    public static final Setting MENU_ANIM = Setting.toggle("menuAnim", "Анимации меню", true);
    public static final List<Setting> GLOBAL = List.of(SHOW_HUD, SHADOW, HUD_BG, HUD_OPACITY, MENU_ANIM);

    // статистика: хранится только в основном конфиге (в слоты не попадает)
    public static final Setting STATS = Setting.toggle("stats", "Статистика и значок мода у ников", false);
    public static final List<Setting> GLOBAL_UI = List.of(SHOW_HUD, SHADOW, HUD_BG, HUD_OPACITY, MENU_ANIM, STATS);
    /** Номер текста согласия. При смене текста (например, добавили значок у ников) вопрос задаётся заново. */
    public static final int CONSENT_VERSION = 2;
    public static int consentVersion;
    public static boolean telemetryAsked() { return consentVersion >= CONSENT_VERSION; }
    private static String installId = "";

    /** Настройки для вкладки «Настройки»: строка про статистику видна, только если задан адрес сервера. */
    public static List<Setting> globalUi() { return Telemetry.available() ? GLOBAL_UI : GLOBAL; }

    /** Случайный ID установки, не связан с аккаунтом Minecraft. */
    public static synchronized String installId() {
        if (installId.isEmpty()) {
            installId = UUID.randomUUID().toString();
            save();
        }
        return installId;
    }

    public static boolean showHud() { return SHOW_HUD.on(); }
    public static boolean shadow() { return SHADOW.on(); }
    public static boolean hudBg() { return HUD_BG.on(); }
    public static float opacity() { return HUD_OPACITY.value / 100f; }
    public static boolean menuAnim() { return MENU_ANIM.on(); }

    private static Path dir() { return FabricLoader.getInstance().getConfigDir(); }
    private static Path mainPath() { return dir().resolve("3loyclient.properties"); }
    public static Path slotPath(int i) { return dir().resolve("3loyclient_slot" + i + ".properties"); }

    public static void load() { read(mainPath()); }
    public static void save() { write(mainPath()); }

    public static boolean slotExists(int i) { return Files.exists(slotPath(i)); }
    public static boolean saveSlot(int i) { return write(slotPath(i)); }
    public static boolean loadSlot(int i) {
        if (!slotExists(i)) return false;
        boolean ok = read(slotPath(i));
        if (ok) save();
        return ok;
    }

    private static boolean write(Path file) {
        Properties p = new Properties();
        p.setProperty("accent", String.valueOf(accent));
        if (file.equals(mainPath())) {
            p.setProperty("stats", String.valueOf(STATS.value));
            p.setProperty("consentVersion", String.valueOf(consentVersion));
            p.setProperty("installId", installId);
        }
        for (Setting s : GLOBAL) p.setProperty("g." + s.id, String.valueOf(s.value));
        for (LoyModule m : LoyModule.ALL) {
            p.setProperty("mod." + m.id, String.valueOf(m.enabled));
            if (m.hudType != 0 && m.placed) p.setProperty("pos." + m.id, m.x + "," + m.y);
            for (Setting s : m.settings) p.setProperty("set." + m.id + "." + s.id, String.valueOf(s.value));
        }
        try (Writer w = Files.newBufferedWriter(file)) {
            p.store(w, "3loy Visuals config");
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    private static boolean read(Path file) {
        if (!Files.exists(file)) return false;
        Properties p = new Properties();
        try (Reader r = Files.newBufferedReader(file)) {
            p.load(r);
        } catch (IOException e) {
            return false;
        }
        accent = (int) num(p.getProperty("accent"), accent);
        if (file.equals(mainPath())) {
            STATS.value = (float) num(p.getProperty("stats"), STATS.value);
            STATS.anim = STATS.on() ? 1f : 0f;
            consentVersion = (int) num(p.getProperty("consentVersion"), 0);
            installId = p.getProperty("installId", "");
        }
        for (Setting s : GLOBAL) loadSetting(p, "g." + s.id, s);
        for (LoyModule m : LoyModule.ALL) {
            String en = p.getProperty("mod." + m.id);
            if (en != null) m.enabled = Boolean.parseBoolean(en);
            String pos = p.getProperty("pos." + m.id);
            if (pos != null && pos.contains(",")) {
                String[] parts = pos.split(",");
                m.x = (int) num(parts[0], m.x);
                m.y = (int) num(parts[1], m.y);
                m.placed = true;
            }
            for (Setting s : m.settings) {
                loadSetting(p, "set." + m.id + "." + s.id, s);
                s.anim = s.on() ? 1f : 0f;
            }
        }
        for (Setting s : GLOBAL) s.anim = s.on() ? 1f : 0f;
        return true;
    }

    private static void loadSetting(Properties p, String key, Setting s) {
        String v = p.getProperty(key);
        if (v != null) s.value = (float) num(v, s.value);
    }

    private static double num(String v, double fallback) {
        if (v == null) return fallback;
        try {
            return Double.parseDouble(v.trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
