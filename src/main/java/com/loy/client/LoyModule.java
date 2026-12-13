package com.loy.client;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Модуль клиента. hudType: 0 — без HUD, 1 — текстовая плашка, 2 — блок (клавиши, броня...). */
public final class LoyModule {
    public enum Cat {
        HUD("ИНТЕРФЕЙС"), UTILITY("УТИЛИТЫ"), VISUAL("ВИЗУАЛЫ");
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
        new LoyModule("fps", "FPS", "Кадры в секунду", Cat.HUD, I_BARS, 1, true),
        new LoyModule("coords", "Coordinates", "Твои координаты XYZ", Cat.HUD, I_PIN, 1, true,
            Setting.toggle("decimals", "Показывать дробную часть", false)),
        new LoyModule("cps", "CPS", "Клики в секунду", Cat.HUD, I_MOUSE, 1, true,
            Setting.toggle("right", "Показывать правую кнопку", false)),
        new LoyModule("clock", "Clock", "Реальное время", Cat.HUD, I_CLOCK, 1, false,
            Setting.toggle("h24", "24-часовой формат", true),
            Setting.toggle("seconds", "Показывать секунды", false)),
        new LoyModule("ping", "Ping", "Задержка до сервера", Cat.HUD, I_WIFI, 1, false),
        new LoyModule("speed", "Speed", "Скорость движения", Cat.HUD, I_GAUGE, 1, false,
            Setting.toggle("kmh", "Км/ч вместо блоков/с", false)),
        new LoyModule("direction", "Direction", "Куда ты смотришь", Cat.HUD, I_ARROW, 1, false),
        new LoyModule("memory", "Memory", "Использование оперативной памяти", Cat.HUD, I_CHIP, 1, false),
        new LoyModule("reach", "Reach", "Дистанция последнего удара", Cat.HUD, I_REACH, 1, false),
        new LoyModule("keys", "Keystrokes", "WASD, кнопки мыши и пробел", Cat.HUD, I_KEYS, 2, true,
            Setting.toggle("mouse", "Кнопки мыши", true),
            Setting.toggle("space", "Пробел", true)),
        new LoyModule("armor", "Armor Status", "Броня и её прочность", Cat.HUD, I_SHIELD, 2, true,
            Setting.toggle("durability", "Показывать прочность", true),
            Setting.toggle("vertical", "Вертикальный вид", false)),
        new LoyModule("potion", "Potion Effects", "Активные эффекты с таймером", Cat.HUD, I_FLASK, 2, true),
        new LoyModule("items", "Item Counter", "Тотемы, яблоки, жемчуг, кристаллы", Cat.HUD, I_BOX, 2, false,
            Setting.toggle("totem", "Тотемы", true),
            Setting.toggle("gapple", "Золотые яблоки", true),
            Setting.toggle("pearl", "Эндер-жемчуг", true),
            Setting.toggle("crystal", "Кристаллы энда", true)),
        new LoyModule("zoom", "Zoom", "Зажми C, чтобы приблизить", Cat.UTILITY, I_LENS, 0, true,
            Setting.slider("fov", "Угол зума", 30f, 60f, 1f, 30f),
            Setting.toggle("smooth", "Плавный зум", true)),
        new LoyModule("sprint", "Toggle Sprint", "Постоянный спринт при ходьбе", Cat.UTILITY, I_RUN, 0, false),
        new LoyModule("fullbright", "Fullbright", "Видно в темноте", Cat.VISUAL, I_SUN, 0, false),
        new LoyModule("crosshair", "Crosshair", "Свой прицел", Cat.VISUAL, I_CROSS, 0, false,
            Setting.slider("size", "Размер", 1f, 15f, 1f, 6f),
            Setting.slider("gap", "Зазор", 0f, 10f, 1f, 3f),
            Setting.slider("thickness", "Толщина", 1f, 4f, 1f, 1f),
            Setting.toggle("dot", "Точка в центре", false),
            Setting.toggle("accent", "Цвет акцента", true))
    );

    private static final Map<String, LoyModule> BY_ID = new HashMap<>();
    static { for (LoyModule m : ALL) BY_ID.put(m.id, m); }

    public static LoyModule get(String id) {
        LoyModule m = BY_ID.get(id);
        if (m == null) throw new IllegalArgumentException(id);
        return m;
    }
}
