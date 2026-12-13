package com.loy.client;

import java.util.List;

/** Модуль в меню. implemented=false — карточка есть, но функция ещё не написана (бейдж SOON). */
public final class LoyModule {
    public final String id;
    public final String name;
    public final String[] icon; // 8x8, '#' = закрашено
    public final boolean implemented;
    public boolean enabled;

    private LoyModule(String id, String name, String[] icon, boolean implemented, boolean enabled) {
        this.id = id; this.name = name; this.icon = icon; this.implemented = implemented; this.enabled = enabled;
    }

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
    private static final String[] I_FLASK = {
        "..####..", "...##...", "...##...", "..#..#..", ".#....#.", "#.####.#", "#......#", ".######."};
    private static final String[] I_SHIELD = {
        "########", "#......#", "#......#", "#......#", ".#....#.", ".#....#.", "..#..#..", "...##..."};
    private static final String[] I_LENS = {
        "..####..", ".#....#.", "#......#", "#......#", "#......#", ".#....#.", "..####.#", ".......#"};
    private static final String[] I_STAR = {
        "...##...", "...##...", "########", ".######.", "..####..", ".##..##.", ".#....#.", "#......#"};
    private static final String[] I_CROSS = {
        "...##...", "...##...", "...##...", "########", "########", "...##...", "...##...", "...##..."};
    private static final String[] I_BLUR = {
        "#.#.#.#.", ".#.#.#.#", "#.#.#.#.", ".#.#.#.#", "#.#.#.#.", ".#.#.#.#", "#.#.#.#.", ".#.#.#.#"};

    public static final List<LoyModule> ALL = List.of(
        new LoyModule("fps",    "FPS",           I_BARS,   true,  true),
        new LoyModule("coords", "Coordinates",   I_PIN,    true,  true),
        new LoyModule("cps",    "CPS",           I_MOUSE,  true,  true),
        new LoyModule("clock",  "Clock",         I_CLOCK,  true,  false),
        new LoyModule("ping",   "Ping",          I_WIFI,   true,  false),
        new LoyModule("keys",   "Keystrokes",    I_KEYS,   true,  true),
        new LoyModule("potion", "Potion Effects", I_FLASK, false, false),
        new LoyModule("armor",  "Armor Status",  I_SHIELD, false, false),
        new LoyModule("zoom",   "Zoom",          I_LENS,   false, false),
        new LoyModule("cross",  "Crosshair",     I_CROSS,  false, false),
        new LoyModule("blur",   "Motion Blur",   I_BLUR,   false, false),
        new LoyModule("sky",    "Custom Sky",    I_STAR,   false, false)
    );

    public static LoyModule get(String id) {
        for (LoyModule m : ALL) if (m.id.equals(id)) return m;
        throw new IllegalArgumentException(id);
    }
}
