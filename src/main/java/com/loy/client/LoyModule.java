package com.loy.client;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Модуль клиента. hudType: 0 — без HUD, 1 — текстовая плашка, 2 — блок (клавиши, броня...). */
public final class LoyModule {
    public enum Cat {
        HUD("HUD"), UTILITY("UTILITY"), VISUAL("VISUAL");
        public final String label;
        Cat(String l) { label = l; }
    }

    public final String id;
    public final String name;
    public final String desc;
    public final Cat cat;
    public final String[] icon;
    public final int hudType;
    public final List<Setting> settings;
    public boolean enabled;

    // положение и размер на экране (для HUD-модулей)
    public int x, y, w, h;
    public boolean placed;
    public float anim;

    private LoyModule(String id, String name, String desc, Cat cat, String[] icon, int hudType, boolean enabled, Setting... s) {
        this.id = id; this.name = name; this.desc = desc; this.cat = cat; this.icon = icon;
        this.hudType = hudType; this.enabled = enabled; this.settings = List.of(s);
        this.anim = enabled ? 1f : 0f;
    }

    public Setting s(String sid) {
        for (Setting st : settings) if (st.id.equals(sid)) return st;
        throw new IllegalArgumentException(id + "." + sid);
    }

    // ---- иконки 8x8 ----
    private static final String[] I_BARS = {
        "........", "......#.", "....#.#.", "..#.#.#.", "..#.#.#.", "#.#.#.#.", "#.#.#.#.", "########"};
    private static final String[] I_PIN = {
        "..####..", ".######.", ".##..##.", ".##..##.", ".######.", "..####..", "...##...", "...#...."};
    private static final String[] I_MOUSE = {
        "..####..", ".#.##.#.", "#..##..#", "#......#", "#......#", "#......#", ".#....#.", "..####.."};
    private static final String[] I_CLOCK = {
        "..####..", ".#..#.#.", "#...#..#", "#...##.#", "#......#", "#......#", ".#....#.", "..####.."};
    private static final String[] I_WIFI = {
        "........", ".######.", "#......#", "..####..", ".#....#.", "...##...", "........", "...##..."};
    private static final String[] I_KEYS = {
        "..####..", "..#..#..", "..####..", "........", "####.###", "#..#.#..", "####.###", "........"};
    private static final String[] I_GAUGE = {
        "..####..", ".#....#.", "#..#...#", "#...#..#", "#....#.#", "#......#", ".#....#.", "..####.."};
    private static final String[] I_ARROW = {
        "...##...", "..####..", ".######.", "########", "...##...", "...##...", "...##...", "...##..."};
    private static final String[] I_CHIP = {
        ".#.#.#..", "########", "#......#", "#.####.#", "#.####.#", "#......#", "########", ".#.#.#.."};
    private static final String[] I_REACH = {
        "........", "..#..#..", ".#....#.", "########", ".#....#.", "..#..#..", "........", "........"};
    private static final String[] I_SHIELD = {
        "########", "#......#", "#......#", "#......#", ".#....#.", ".#....#.", "..#..#..", "...##..."};
    private static final String[] I_FLASK = {
        "..####..", "...##...", "...##...", "..#..#..", ".#....#.", "#.####.#", "#......#", ".######."};
    private static final String[] I_BOX = {
        "########", "#......#", "########", "#.####.#", "#.#..#.#", "#.####.#", "#......#", "########"};
    private static final String[] I_LENS = {
        "..####..", ".#....#.", "#......#", "#......#", "#......#", ".#....#.", "..####.#", ".......#"};
    private static final String[] I_RUN = {
        "...##...", "...##...", ".######.", "#.#..#.#", "..#..#..", "..#..#..", ".#....#.", "#......#"};
    private static final String[] I_SUN = {
        "...#....", ".#.#.#..", "..###...", "#######.", "..###...", ".#.#.#..", "...#....", "........"};
    private static final String[] I_CROSS = {
        "...##...", "...##...", "...##...", "########", "########", "...##...", "...##...", "...##..."};

    public static final List<LoyModule> ALL = List.of(
        new LoyModule("fps", "FPS", "Frames per second", Cat.HUD, I_BARS, 1, true),
        new LoyModule("coords", "Coordinates", "Your XYZ position", Cat.HUD, I_PIN, 1, true,
            Setting.toggle("decimals", "Show decimals", false)),
        new LoyModule("cps", "CPS", "Clicks per second", Cat.HUD, I_MOUSE, 1, true,
            Setting.toggle("right", "Show right click", false)),
        new LoyModule("clock", "Clock", "Real time", Cat.HUD, I_CLOCK, 1, false,
            Setting.toggle("h24", "24-hour format", true),
            Setting.toggle("seconds", "Show seconds", false)),
        new LoyModule("ping", "Ping", "Server latency", Cat.HUD, I_WIFI, 1, false),
        new LoyModule("speed", "Speed", "Movement speed", Cat.HUD, I_GAUGE, 1, false,
            Setting.toggle("kmh", "Use km/h", false)),
        new LoyModule("direction", "Direction", "Where you are facing", Cat.HUD, I_ARROW, 1, false),
        new LoyModule("memory", "Memory", "RAM usage", Cat.HUD, I_CHIP, 1, false),
        new LoyModule("reach", "Reach", "Distance of your last hit", Cat.HUD, I_REACH, 1, false),
        new LoyModule("keys", "Keystrokes", "WASD, mouse and space", Cat.HUD, I_KEYS, 2, true,
            Setting.toggle("mouse", "Mouse buttons", true),
            Setting.toggle("space", "Space bar", true)),
        new LoyModule("armor", "Armor Status", "Armor and durability", Cat.HUD, I_SHIELD, 2, true,
            Setting.toggle("durability", "Show durability", true),
            Setting.toggle("vertical", "Vertical layout", false)),
        new LoyModule("potion", "Potion Effects", "Active effects with timers", Cat.HUD, I_FLASK, 2, true),
        new LoyModule("items", "Item Counter", "Totems, gapples, pearls, crystals", Cat.HUD, I_BOX, 2, false,
            Setting.toggle("totem", "Totems", true),
            Setting.toggle("gapple", "Golden apples", true),
            Setting.toggle("pearl", "Ender pearls", true),
            Setting.toggle("crystal", "End crystals", true)),
        new LoyModule("zoom", "Zoom", "Hold C to zoom in", Cat.UTILITY, I_LENS, 0, true,
            Setting.slider("fov", "Zoom FOV", 30f, 60f, 1f, 30f),
            Setting.toggle("smooth", "Smooth zoom", true)),
        new LoyModule("sprint", "Toggle Sprint", "Always sprint while walking", Cat.UTILITY, I_RUN, 0, false),
        new LoyModule("fullbright", "Fullbright", "See in the dark", Cat.VISUAL, I_SUN, 0, false),
        new LoyModule("crosshair", "Crosshair", "Custom crosshair", Cat.VISUAL, I_CROSS, 0, false,
            Setting.slider("size", "Size", 1f, 15f, 1f, 6f),
            Setting.slider("gap", "Gap", 0f, 10f, 1f, 3f),
            Setting.slider("thickness", "Thickness", 1f, 4f, 1f, 1f),
            Setting.toggle("dot", "Center dot", false),
            Setting.toggle("accent", "Use accent color", true))
    );

    private static final Map<String, LoyModule> BY_ID = new HashMap<>();
    static { for (LoyModule m : ALL) BY_ID.put(m.id, m); }

    public static LoyModule get(String id) {
        LoyModule m = BY_ID.get(id);
        if (m == null) throw new IllegalArgumentException(id);
        return m;
    }
}
