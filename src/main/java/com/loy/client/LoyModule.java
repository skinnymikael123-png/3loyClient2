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

    /** Есть ли у модуля страница с настройками (или особая страница). */
    public boolean hasPage() { return !settings.isEmpty(); }

    /** Включает или выключает модуль и сохраняет конфиг. */
    public void toggle() {
        enabled = !enabled;
        LoyConfig.save();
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
    private static final String[] I_EYE = {
        "........", "..####..", ".#....#.", "#..##..#", "#..##..#", ".#....#.", "..####..", "........"};
    private static final String[] I_CROSS = {
        "...##...", "...##...", "...##...", "########", "########", "...##...", "...##...", "...##..."};

    public static final List<LoyModule> ALL = List.of(
        new LoyModule("hub", "HUB", "FPS, пинг, IP сервера и название клиента в одной строке", Cat.HUD, I_BARS, 1, true,
            Setting.toggle("logo", "Логотип", true),
            Setting.toggle("name", "Название клиента", true),
            Setting.toggle("server", "IP сервера", true),
            Setting.toggle("ping", "Пинг", true),
            Setting.toggle("fps", "FPS", true),
            Setting.slider("fpsAdd", "Прибавка к FPS", 0f, 1000f, 10f, 500f),
            Setting.toggle("cps", "CPS", false),
            Setting.toggle("coords", "Координаты", false),
            Setting.toggle("decimals", "Дробные координаты", false)),
        new LoyModule("keys", "Keystrokes", "WASD, кнопки мыши и пробел", Cat.HUD, I_KEYS, 2, true,
            Setting.toggle("mouse", "Кнопки мыши", true),
            Setting.toggle("space", "Пробел", true)),
        new LoyModule("armor", "Armor Status", "Броня и её прочность", Cat.HUD, I_SHIELD, 2, true,
            Setting.toggle("durability", "Показывать прочность", true),
            Setting.toggle("vertical", "Вертикальный вид", false)),
        new LoyModule("potion", "Potion Effects", "Активные эффекты с таймером", Cat.HUD, I_FLASK, 2, true),
        new LoyModule("zoom", "Zoom", "Зажми C, чтобы приблизить", Cat.UTILITY, I_LENS, 0, true,
            Setting.slider("fov", "Угол зума", 30f, 60f, 1f, 30f),
            Setting.toggle("smooth", "Плавный зум", true)),
        new LoyModule("freelook", "Free Look", "Зажми Alt, чтобы осмотреться, не поворачивая персонажа", Cat.UTILITY, I_EYE, 0, true),
        new LoyModule("sprint", "Toggle Sprint", "Постоянный спринт при ходьбе", Cat.UTILITY, I_RUN, 0, false),
        new LoyModule("fullbright", "Fullbright", "Видно в темноте", Cat.VISUAL, I_SUN, 0, false),
        new LoyModule("crosshair", "Crosshair", "Свой аккуратный прицел", Cat.VISUAL, I_CROSS, 0, true,
            Setting.slider("size", "Длина линий", 2f, 15f, 1f, 5f),
            Setting.slider("gap", "Зазор в центре", 0f, 10f, 1f, 3f),
            Setting.slider("thickness", "Толщина", 1f, 4f, 1f, 1f),
            Setting.toggle("dot", "Точка в центре", false),
            Setting.toggle("outline", "Тёмный контур", true),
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
