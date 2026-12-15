package com.loy.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.client.util.Window;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Логика и отрисовка HUD-модулей и функциональных модулей. */
public final class LoyHud {
    private LoyHud() {}

    private static final LoyAnim.Clock CLOCK = new LoyAnim.Clock();

    // CPS
    private static final ArrayDeque<Long> lClicks = new ArrayDeque<>();
    private static final ArrayDeque<Long> rClicks = new ArrayDeque<>();
    private static boolean lDown, rDown;

    // зум и ночное зрение
    private static Integer origFov = null;
    private static float curFov;
    private static boolean fbApplied;

    // анимация клавиш
    private static final float[] keyA = new float[7];

    private static final EquipmentSlot[] ARMOR = {
        EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final String[] ROMAN = {"", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};

    // ------------------------------------------------------------------ tick

    public static void tick(MinecraftClient mc) {
        FreeLook.update(mc);
        PlayerEntity p = mc.player;
        if (p == null) return;

        // авто-спринт
        if (LoyModule.get("sprint").enabled && mc.currentScreen == null
                && mc.options.forwardKey.isPressed() && !p.isSneaking()
                && !p.horizontalCollision && !p.isUsingItem()
                && p.getHungerManager().getFoodLevel() > 6) {
            p.setSprinting(true);
        }

        // fullbright через локальное ночное зрение
        if (LoyModule.get("fullbright").enabled) {
            StatusEffectInstance cur = p.getStatusEffect(StatusEffects.NIGHT_VISION);
            if (cur == null || cur.getDuration() < 400) {
                p.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, 1_000_000, 0, false, false, false));
            }
            fbApplied = true;
        } else if (fbApplied) {
            StatusEffectInstance cur = p.getStatusEffect(StatusEffects.NIGHT_VISION);
            if (cur != null && cur.getDuration() > 100_000) p.removeStatusEffect(StatusEffects.NIGHT_VISION);
            fbApplied = false;
        }

        // зум
        LoyModule z = LoyModule.get("zoom");
        boolean want = z.enabled && LoyClient.zoomHeld() && mc.currentScreen == null;
        var fovOpt = mc.options.getFov();
        boolean smooth = z.s("smooth").on();
        if (want) {
            if (origFov == null) {
                origFov = fovOpt.getValue();
                curFov = origFov;
            }
            float target = z.s("fov").value;
            curFov = smooth ? curFov + (target - curFov) * 0.4f : target;
            fovOpt.setValue(Math.round(curFov));
        } else if (origFov != null) {
            curFov = smooth ? curFov + (origFov - curFov) * 0.4f : origFov;
            if (!smooth || Math.abs(curFov - origFov) < 1.5f) {
                fovOpt.setValue(origFov);
                origFov = null;
            } else {
                fovOpt.setValue(Math.round(curFov));
            }
        }
    }

    public static void restoreFov(MinecraftClient mc) {
        if (origFov != null) {
            mc.options.getFov().setValue(origFov);
            origFov = null;
        }
    }

    // ------------------------------------------------------------------ CPS

    private static void pollClicks(MinecraftClient mc) {
        if (mc.getWindow() == null) return;
        long h = mc.getWindow().getHandle();
        boolean l = GLFW.glfwGetMouseButton(h, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        boolean r = GLFW.glfwGetMouseButton(h, GLFW.GLFW_MOUSE_BUTTON_RIGHT) == GLFW.GLFW_PRESS;
        long now = System.currentTimeMillis();
        if (mc.currentScreen == null) {
            if (l && !lDown) lClicks.add(now);
            if (r && !rDown) rClicks.add(now);
        }
        lDown = l;
        rDown = r;
        while (!lClicks.isEmpty() && now - lClicks.peekFirst() > 1000) lClicks.pollFirst();
        while (!rClicks.isEmpty() && now - rClicks.peekFirst() > 1000) rClicks.pollFirst();
    }

    // ------------------------------------------------------------------ render

    public static void render(DrawContext c) {
        MinecraftClient mc = MinecraftClient.getInstance();
        pollClicks(mc);
        float dt = CLOCK.dt();
        Theme.prepare(c);
        FreeLook.update(mc);
        if (mc.player == null || mc.options.hudHidden) return;

        Window win = mc.getWindow();
        int sw = win.getScaledWidth(), sh = win.getScaledHeight();
        TextRenderer tr = mc.textRenderer;
        boolean editing = mc.currentScreen instanceof EditHudScreen;

        for (LoyModule m : LoyModule.ALL) {
            if (m.hudType == 0) continue;
            m.anim = LoyAnim.approach(m.anim, (LoyConfig.showHud() && m.enabled) ? 1f : 0f, 14f, dt);
            if (m.anim < 0.02f) { m.w = 0; m.h = 0; continue; }
            placeDefaults(m, sw, sh);
            if (m.w > 0) {
                m.x = Math.max(0, Math.min(m.x, Math.max(0, sw - m.w)));
                m.y = Math.max(0, Math.min(m.y, Math.max(0, sh - m.h)));
            }
            drawModule(c, tr, mc, m, dt, editing);
        }
    }

    private static void placeDefaults(LoyModule m, int sw, int sh) {
        if (m.placed) return;
        switch (m.id) {
            case "hub" -> { m.x = 6; m.y = 6; }
            case "keys" -> { m.x = 6; m.y = 28; }
            case "armor" -> { m.x = sw - 150; m.y = sh / 2 - 20; }
            case "potion" -> { m.x = sw - 100; m.y = 6; }
            default -> { m.x = 6; m.y = 6; }
        }
        m.placed = true;
    }

    private static void drawModule(DrawContext c, TextRenderer tr, MinecraftClient mc, LoyModule m, float dt, boolean editing) {
        switch (m.id) {
            case "hub" -> hub(c, tr, mc, m);
            case "keys" -> keystrokes(c, tr, mc, m, dt);
            case "armor" -> armor(c, tr, mc, m);
            case "potion" -> potions(c, tr, mc, m, editing);
            default -> { }
        }
    }

    // ---- общие рисовалки ----

    private static int bg(float al) {
        return Theme.a(Theme.BG, (LoyConfig.hudBg() ? LoyConfig.opacity() : 0.25f) * al);
    }

    /** Минималистичная панель: тёмный фон, градиентная полоска слева и тонкая линия снизу. */
    private static void panel(DrawContext c, int x, int y, int w, int h, float al) {
        Theme.rrect(c, x, y, w, h, bg(al));
        for (int i = 0; i < h - 2; i++) {
            int col = Theme.lerp(Theme.accent(), Theme.accent2(), i / (float) Math.max(1, h - 3));
            c.fill(x, y + 1 + i, x + 2, y + 2 + i, Theme.a(col, al));
        }
        Theme.gradH(c, x + 2, y + h - 1, Math.max(1, w - 4), 1,
                Theme.a(Theme.accent(), 0.55f * al), Theme.a(Theme.accent2(), 0.55f * al));
    }

    /** Y для вертикального центрирования мелкого текста внутри блока высотой h. */
    private static float ty(int y, int h) { return y + (h - 9f * Theme.hudScale()) / 2f; }

    // ---- HUB: одна строка-«таблетка» ----

    private static int hubHeight() { return Math.round(9f * Theme.hudScale()) + 7; }

    private static String fitIp(String s) { return s.length() > 26 ? s.substring(0, 24) + ".." : s; }

    /** Собирает значения для HUB по настройкам модуля. Каждый элемент: {значение, единица}. */
    private static List<String[]> hubSegments(MinecraftClient mc, LoyModule m) {
        List<String[]> segs = new ArrayList<>();
        if (m.s("name").on()) segs.add(new String[]{"3loyClient", ""});
        if (m.s("server").on()) {
            ServerInfo si = mc.getCurrentServerEntry();
            segs.add(new String[]{si != null ? fitIp(si.address) : "Одиночная игра", ""});
        }
        if (m.s("ping").on()) {
            int ping = 0;
            if (mc.getNetworkHandler() != null && mc.player != null) {
                PlayerListEntry e = mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
                if (e != null) ping = e.getLatency();
            }
            segs.add(new String[]{String.valueOf(ping), "ms"});
        }
        if (m.s("fps").on()) segs.add(new String[]{String.valueOf(mc.getCurrentFps() + (int) m.s("fpsAdd").value), "FPS"});
        if (m.s("cps").on()) segs.add(new String[]{String.valueOf(lClicks.size()), "CPS"});
        if (m.s("coords").on() && mc.player != null) {
            PlayerEntity p = mc.player;
            String v = m.s("decimals").on()
                    ? String.format(Locale.ROOT, "%.1f %.1f %.1f", p.getX(), p.getY(), p.getZ())
                    : (int) Math.floor(p.getX()) + " " + (int) Math.floor(p.getY()) + " " + (int) Math.floor(p.getZ());
            segs.add(new String[]{v, ""});
        }
        return segs;
    }

    private static int segWidth(TextRenderer tr, String[] s) {
        return Theme.widthS(tr, s[1].isEmpty() ? s[0] : s[0] + " " + s[1]);
    }

    public static int pillWidth(TextRenderer tr, List<String[]> segs, boolean logo) {
        int h = hubHeight();
        int w = 6;
        if (logo) w += (h - 6) + 5;
        for (int i = 0; i < segs.size(); i++) {
            w += segWidth(tr, segs.get(i));
            if (i < segs.size() - 1) w += 9;
        }
        return w + 6;
    }

    /** Рисует плашку: [логотип] значение | значение | значение. Используется и в игре, и на главном экране. */
    public static void drawPill(DrawContext c, TextRenderer tr, int x, int y, List<String[]> segs, boolean logo, float al) {
        int h = hubHeight();
        int w = pillWidth(tr, segs, logo);
        float bgA = Math.max(0.55f, LoyConfig.hudBg() ? LoyConfig.opacity() : 0.4f);
        Theme.pill(c, x, y, w, h, Theme.a(Theme.accent(), 0.30f * al));
        Theme.pill(c, x + 1, y + 1, w - 2, h - 2, Theme.a(Theme.BG, bgA * al));

        int cx = x + 6;
        if (logo) {
            Logo.emblem(c, cx - 1, y + 3, h - 6, al, false);
            cx += (h - 6) + 5;
        }
        float ty = ty(y, h);
        boolean sh = LoyConfig.shadow();
        for (int i = 0; i < segs.size(); i++) {
            String[] s = segs.get(i);
            Theme.textS(c, tr, s[0], cx, ty, Theme.a(Theme.TEXT, al), sh);
            if (!s[1].isEmpty()) {
                int vw = Theme.widthS(tr, s[0] + " ");
                Theme.textS(c, tr, s[1], cx + vw, ty, Theme.a(Theme.accentLight(), al), sh);
            }
            cx += segWidth(tr, s);
            if (i < segs.size() - 1) {
                cx += 4;
                c.fill(cx, y + 3, cx + 1, y + h - 3, Theme.a(Theme.TEXT_DIM, 0.35f * al));
                cx += 5;
            }
        }
    }

    private static void hub(DrawContext c, TextRenderer tr, MinecraftClient mc, LoyModule m) {
        float al = m.anim;
        List<String[]> segs = hubSegments(mc, m);
        boolean logo = m.s("logo").on();
        if (segs.isEmpty() && !logo) { m.w = 0; m.h = 0; return; }
        m.w = pillWidth(tr, segs, logo);
        m.h = hubHeight();
        int x = m.x - (int) ((1f - al) * 10f);
        drawPill(c, tr, x, m.y, segs, logo, al);
    }

    private static void key(DrawContext c, TextRenderer tr, int x, int y, int w, int h, String label, float press, float al) {
        int base = Theme.a(Theme.BG, (LoyConfig.hudBg() ? Math.max(0.55f, LoyConfig.opacity()) : 0.35f) * al);
        Theme.rrect(c, x, y, w, h, base);
        if (press > 0.01f) {
            for (int i = 0; i < h; i++) {
                int col = Theme.a(Theme.lerp(Theme.accent(), Theme.accent2(), i / (float) Math.max(1, h - 1)), 0.95f * press * al);
                int ins = (i == 0 || i == h - 1) ? 1 : 0;
                c.fill(x + ins, y + i, x + w - ins, y + i + 1, col);
            }
        }
        int lc = Theme.a(Theme.lerp(Theme.TEXT_DIM, Theme.TEXT, press), al);
        if (!label.isEmpty()) {
            Theme.textS(c, tr, label, x + (w - Theme.widthS(tr, label)) / 2f, ty(y, h), lc, false);
        } else {
            c.fill(x + w / 2 - 8, y + h / 2, x + w / 2 + 8, y + h / 2 + 1, lc);
        }
    }

    // ---- блоки ----

    private static void keystrokes(DrawContext c, TextRenderer tr, MinecraftClient mc, LoyModule m, float dt) {
        float al = m.anim;
        boolean mouse = m.s("mouse").on(), space = m.s("space").on();
        boolean[] down = {
            mc.options.forwardKey.isPressed(), mc.options.leftKey.isPressed(),
            mc.options.backKey.isPressed(), mc.options.rightKey.isPressed(),
            mc.options.attackKey.isPressed(), mc.options.useKey.isPressed(),
            mc.options.jumpKey.isPressed()};
        for (int i = 0; i < keyA.length; i++) keyA[i] = LoyAnim.approach(keyA[i], down[i] ? 1f : 0f, 22f, dt);

        int x = m.x - (int) ((1f - al) * 10f), y = m.y;
        key(c, tr, x + 18, y, 16, 16, "W", keyA[0], al);
        key(c, tr, x, y + 18, 16, 16, "A", keyA[1], al);
        key(c, tr, x + 18, y + 18, 16, 16, "S", keyA[2], al);
        key(c, tr, x + 36, y + 18, 16, 16, "D", keyA[3], al);
        int cy = 36;
        if (mouse) {
            key(c, tr, x, y + cy, 25, 14, "LMB", keyA[4], al);
            key(c, tr, x + 27, y + cy, 25, 14, "RMB", keyA[5], al);
            cy += 16;
        }
        if (space) {
            key(c, tr, x, y + cy, 52, 8, "", keyA[6], al);
            cy += 10;
        }
        m.w = 52;
        m.h = cy - 2;
    }

    /** Броня: компактные ячейки с иконкой, тонкой полоской прочности и маленьким процентом. */
    private static void armor(DrawContext c, TextRenderer tr, MinecraftClient mc, LoyModule m) {
        boolean dur = m.s("durability").on(), vert = m.s("vertical").on();
        float al = m.anim;
        int x = m.x - (int) ((1f - al) * 10f), y = m.y;
        int gap = 3;
        int cw = vert ? (dur ? 46 : 20) : 22;
        int ch = vert ? 20 : (dur ? 31 : 20);
        for (int i = 0; i < 4; i++) {
            int cx = vert ? x : x + i * (cw + gap);
            int cy = vert ? y + i * (ch + gap) : y;
            Theme.rrect(c, cx, cy, cw, ch, bg(al));
            ItemStack st = mc.player.getEquippedStack(ARMOR[i]);
            if (st.isEmpty()) continue;
            int ix = vert ? cx + 2 : cx + (cw - 16) / 2;
            if (al > 0.6f) c.drawItem(st, ix, cy + 2);
            if (dur && st.isDamageable()) {
                int max = st.getMaxDamage();
                int pct = Math.max(0, (max - st.getDamage()) * 100 / Math.max(1, max));
                int c1 = pct > 50 ? Theme.accent() : (pct > 25 ? 0xFFFFC857 : 0xFFFF4D6D);
                int c2 = pct > 50 ? Theme.accent2() : c1;
                String s = pct + "%";
                int bx = vert ? cx + 22 : cx + 3;
                int by = vert ? cy + 14 : cy + 20;
                int bw = vert ? cw - 26 : 16;
                c.fill(bx, by, bx + bw, by + 2, Theme.a(Theme.OFF, al));
                int fw = Math.max(1, bw * pct / 100);
                Theme.gradH(c, bx, by, fw, 2, Theme.a(c1, al), Theme.a(c2, al));
                float tx = vert ? cx + 22 : cx + (cw - Theme.widthS(tr, s)) / 2f;
                float tyy = vert ? cy + 3 : cy + 23;
                Theme.textS(c, tr, s, tx, tyy, Theme.a(Theme.TEXT, al), LoyConfig.shadow());
            }
        }
        m.w = vert ? cw : 4 * cw + 3 * gap;
        m.h = vert ? 4 * ch + 3 * gap : ch;
    }

    private static String roman(int n) { return n >= 0 && n < ROMAN.length ? ROMAN[n] : String.valueOf(n); }

    private static void potions(DrawContext c, TextRenderer tr, MinecraftClient mc, LoyModule m, boolean editing) {
        float al = m.anim;
        java.util.List<String[]> rows = new java.util.ArrayList<>();
        for (StatusEffectInstance e : mc.player.getStatusEffects()) {
            int d = e.getDuration();
            if (d > 100_000) continue; // наш fullbright не показываем
            String name = e.getEffectType().value().getName().getString();
            if (e.getAmplifier() > 0) name += " " + roman(e.getAmplifier() + 1);
            String time = d < 0 ? "inf" : String.format(Locale.ROOT, "%d:%02d", d / 20 / 60, (d / 20) % 60);
            rows.add(new String[]{name, time});
        }
        if (rows.isEmpty()) {
            if (!editing) { m.w = 0; m.h = 0; return; }
            rows.add(new String[]{"Potion Effects", "0:00"});
        }
        int h = Math.round(9f * Theme.hudScale()) + 5;
        int w = 0;
        for (String[] r : rows) w = Math.max(w, Theme.widthS(tr, r[0]) + Theme.widthS(tr, r[1]) + 20);
        int x = m.x - (int) ((1f - al) * 10f), y = m.y;
        boolean sh = LoyConfig.shadow();
        for (int i = 0; i < rows.size(); i++) {
            int ry = y + i * (h + 1);
            panel(c, x, ry, w, h, al);
            Theme.textS(c, tr, rows.get(i)[0], x + 6, ty(ry, h), Theme.a(Theme.TEXT, al), sh);
            String t = rows.get(i)[1];
            Theme.textS(c, tr, t, x + w - 5 - Theme.widthS(tr, t), ty(ry, h), Theme.a(Theme.accentLight(), al), sh);
        }
        m.w = w;
        m.h = rows.size() * (h + 1) - 1;
    }

    // ------------------------------------------------------------------ crosshair

    /** Рисует прицел. Если модуль выключен — простой белый прицел (ванильный скрыт прозрачной текстурой). */
    public static void crosshair(DrawContext c) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.options.hudHidden || !mc.options.getPerspective().isFirstPerson()) return;
        Window w = mc.getWindow();
        int cx = w.getScaledWidth() / 2, cy = w.getScaledHeight() / 2;

        LoyModule m = LoyModule.get("crosshair");
        int size = 6, gap = 0, th = 1, col = 0xFFFFFFFF;
        boolean dot = false, outline = true;
        if (m.enabled) {
            size = (int) m.s("size").value;
            gap = (int) m.s("gap").value;
            th = (int) m.s("thickness").value;
            dot = m.s("dot").on();
            outline = m.s("outline").on();
            col = m.s("accent").on() ? Theme.accent() : 0xFFFFFFFF;
        }

        int x0 = cx - th / 2, x1 = x0 + th, y0 = cy - th / 2, y1 = y0 + th;
        int[][] arms = {
            {x0, y0 - gap - size, x1, y0 - gap},
            {x0, y1 + gap, x1, y1 + gap + size},
            {x0 - gap - size, y0, x0 - gap, y1},
            {x1 + gap, y0, x1 + gap + size, y1}
        };
        boolean center = dot || gap == 0;

        if (outline) {
            int shade = Theme.a(0xFF000000, 0.5f);
            for (int[] a : arms) c.fill(a[0] - 1, a[1] - 1, a[2] + 1, a[3] + 1, shade);
            if (center) c.fill(x0 - 1, y0 - 1, x1 + 1, y1 + 1, shade);
        }
        for (int[] a : arms) c.fill(a[0], a[1], a[2], a[3], col);
        if (center) c.fill(x0, y0, x1, y1, col);
    }
}
