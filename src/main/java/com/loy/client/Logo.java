package com.loy.client;

import net.minecraft.client.gui.DrawContext;

import java.util.HashMap;
import java.util.Map;

/** Крупный логотип 3LOY CLIENT: пиксельные буквы 5x7 и эмблема с тройкой. */
public final class Logo {
    private Logo() {}

    private static final Map<Character, String[]> G = new HashMap<>();
    static {
        G.put('3', new String[]{"####.", "....#", "....#", ".###.", "....#", "....#", "####."});
        G.put('L', new String[]{"#....", "#....", "#....", "#....", "#....", "#....", "#####"});
        G.put('O', new String[]{".###.", "#...#", "#...#", "#...#", "#...#", "#...#", ".###."});
        G.put('Y', new String[]{"#...#", "#...#", ".#.#.", "..#..", "..#..", "..#..", "..#.."});
        G.put('C', new String[]{".####", "#....", "#....", "#....", "#....", "#....", ".####"});
        G.put('E', new String[]{"#####", "#....", "#....", "####.", "#....", "#....", "#####"});
        G.put('I', new String[]{"#####", "..#..", "..#..", "..#..", "..#..", "..#..", "#####"});
        G.put('N', new String[]{"#...#", "##..#", "##..#", "#.#.#", "#..##", "#..##", "#...#"});
        G.put('T', new String[]{"#####", "..#..", "..#..", "..#..", "..#..", "..#..", "..#.."});
    }

    public static int width(String s, int scale) {
        return Math.max(0, s.length() * 6 * scale - scale);
    }

    /** Рисует слово пиксельным шрифтом с вертикальным градиентом и тенью. */
    public static void draw(DrawContext c, String s, int x, int y, int scale, int top, int bottom, float alpha) {
        int shadow = Theme.a(0xFF000000, 0.55f * alpha);
        int off = Math.max(1, scale / 2);
        for (int pass = 0; pass < 2; pass++) {
            int cx = x;
            for (int i = 0; i < s.length(); i++) {
                String[] g = G.get(s.charAt(i));
                if (g != null) {
                    for (int r = 0; r < 7; r++) {
                        int col = pass == 0 ? shadow : Theme.a(Theme.lerp(top, bottom, r / 6f), alpha);
                        for (int k = 0; k < 5; k++) {
                            if (g[r].charAt(k) != '#') continue;
                            int px = cx + k * scale + (pass == 0 ? off : 0);
                            int py = y + r * scale + (pass == 0 ? off : 0);
                            c.fill(px, py, px + scale, py + scale, col);
                        }
                    }
                }
                cx += 6 * scale;
            }
        }
    }

    /** Эмблема: красный квадрат с белой тройкой и пульсирующим свечением. */
    public static void emblem(DrawContext c, int x, int y, int size, float alpha) {
        float pulse = 0.5f + 0.5f * (float) Math.sin(System.currentTimeMillis() / 650.0);
        Theme.rrect(c, x - 3, y - 3, size + 6, size + 6, Theme.a(Theme.accent(), (0.16f + 0.20f * pulse) * alpha));
        Theme.rrect(c, x - 1, y - 1, size + 2, size + 2, Theme.a(Theme.accentLight(), alpha));
        Theme.rrect(c, x, y, size, size, Theme.a(Theme.accent(), alpha));
        c.fill(x + 2, y + 2, x + size - 2, y + size / 2, Theme.a(0xFFFFFFFF, 0.10f * alpha));
        int s = Math.max(1, size / 10);
        int gx = x + (size - 5 * s) / 2, gy = y + (size - 7 * s) / 2;
        String[] g = G.get('3');
        int shade = Theme.a(0xFF000000, 0.35f * alpha), white = Theme.a(0xFFFFFFFF, alpha);
        for (int r = 0; r < 7; r++)
            for (int k = 0; k < 5; k++) {
                if (g[r].charAt(k) != '#') continue;
                c.fill(gx + k * s + 1, gy + r * s + 1, gx + k * s + s + 1, gy + r * s + s + 1, shade);
                c.fill(gx + k * s, gy + r * s, gx + k * s + s, gy + r * s + s, white);
            }
    }
}
