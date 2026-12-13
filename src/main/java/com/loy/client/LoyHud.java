package com.loy.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.util.Window;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.hit.HitResult;
import org.lwjgl.glfw.GLFW;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.Locale;

/** Вся логика и отрисовка HUD-модулей и функциональных модулей. */
public final class LoyHud {
    private LoyHud() {}

    private static final LoyAnim.Clock CLOCK = new LoyAnim.Clock();

    // CPS
    private static final ArrayDeque<Long> lClicks = new ArrayDeque<>();
    private static final ArrayDeque<Long> rClicks = new ArrayDeque<>();
    private static boolean lDown, rDown;

    // скорость
    private static double lastX, lastZ, speed;
    private static boolean hasLast;

    // reach
    private static double lastReach = -1;
    private static long lastReachAt;

    // зум и ночное зрение
    private static Integer origFov = null;
    private static float curFov;
    private static boolean fbApplied;

    // анимация клавиш
    private static final float[] keyA = new float[7];

    private static final DateTimeFormatter F24 = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter F24S = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final DateTimeFormatter F12 = DateTimeFormatter.ofPattern("hh:mm a", Locale.ENGLISH);
    private static final DateTimeFormatter F12S = DateTimeFormatter.ofPattern("hh:mm:ss a", Locale.ENGLISH);

    private static final EquipmentSlot[] ARMOR = {
        EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final String[] ROMAN = {"", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};

    private static ItemStack[] icons;

    // ------------------------------------------------------------------ tick

    public static void tick(MinecraftClient mc) {
        PlayerEntity p = mc.player;
        if (p == null) {
            hasLast = false;
            return;
        }

        // скорость
        if (hasLast) {
            double raw = Math.hypot(p.getX() - lastX, p.getZ() - lastZ) * 20.0;
            speed += (raw - speed) * 0.3;
        }
        lastX = p.getX();
        lastZ = p.getZ();
        hasLast = true;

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

    public static void onAttack() {
        MinecraftClient mc = MinecraftClient.getInstance();
        HitResult hr = mc.crosshairTarget;
        if (mc.player != null && hr != null && hr.getType() == HitResult.Type.ENTITY) {
            lastReach = hr.getPos().distanceTo(mc.player.getEyePos());
            lastReachAt = System.currentTimeMillis();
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
            case "fps" -> { m.x = 4; m.y = 4; }
            case "coords" -> { m.x = 4; m.y = 18; }
            case "cps" -> { m.x = 4; m.y = 32; }
            case "clock" -> { m.x = 4; m.y = 46; }
            case "ping" -> { m.x = 4; m.y = 60; }
            case "speed" -> { m.x = 4; m.y = 74; }
            case "direction" -> { m.x = 4; m.y = 88; }
            case "memory" -> { m.x = 4; m.y = 102; }
            case "reach" -> { m.x = 4; m.y = 116; }
            case "keys" -> { m.x = 4; m.y = 136; }
            case "armor" -> { m.x = sw - 92; m.y = sh / 2; }
            case "potion" -> { m.x = sw - 100; m.y = 4; }
            case "items" -> { m.x = sw - 120; m.y = sh - 26; }
            default -> { m.x = 4; m.y = 4; }
        }
        m.placed = true;
    }

    private static void drawModule(DrawContext c, TextRenderer tr, MinecraftClient mc, LoyModule m, float dt, boolean editing) {
        switch (m.id) {
            case "fps" -> box(c, tr, m, "FPS", String.valueOf(mc.getCurrentFps()));
            case "coords" -> {
                PlayerEntity p = mc.player;
                String v = m.s("decimals").on()
                        ? String.format(Locale.ROOT, "%.1f %.1f %.1f", p.getX(), p.getY(), p.getZ())
                        : (int) Math.floor(p.getX()) + " " + (int) Math.floor(p.getY()) + " " + (int) Math.floor(p.getZ());
                box(c, tr, m, "XYZ", v);
            }
            case "cps" -> {
                String v = String.valueOf(lClicks.size());
                if (m.s("right").on()) v += " | " + rClicks.size();
                box(c, tr, m, "CPS", v);
            }
            case "clock" -> {
                boolean h24 = m.s("h24").on(), sec = m.s("seconds").on();
                DateTimeFormatter f = h24 ? (sec ? F24S : F24) : (sec ? F12S : F12);
                box(c, tr, m, "TIME", LocalTime.now().format(f));
            }
            case "ping" -> {
                int ping = 0;
                if (mc.getNetworkHandler() != null) {
                    PlayerListEntry e = mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
                    if (e != null) ping = e.getLatency();
                }
                box(c, tr, m, "PING", ping + " ms");
            }
            case "speed" -> {
                boolean kmh = m.s("kmh").on();
                box(c, tr, m, "SPEED", String.format(Locale.ROOT, "%.1f", speed * (kmh ? 3.6 : 1.0)) + (kmh ? " km/h" : " b/s"));
            }
            case "direction" -> {
                double yaw = ((mc.player.getYaw() % 360.0) + 360.0) % 360.0;
                String[] names = {"S", "SW", "W", "NW", "N", "NE", "E", "SE"};
                box(c, tr, m, "DIR", names[(int) Math.round(yaw / 45.0) % 8]);
            }
            case "memory" -> {
                Runtime r = Runtime.getRuntime();
                long used = (r.totalMemory() - r.freeMemory()) / 1048576L;
                long max = r.maxMemory() / 1048576L;
                box(c, tr, m, "RAM", used + "/" + max + " MB");
            }
            case "reach" -> {
                boolean fresh = lastReach >= 0 && System.currentTimeMillis() - lastReachAt < 5000;
                box(c, tr, m, "REACH", fresh ? String.format(Locale.ROOT, "%.2f", lastReach) : "-");
            }
            case "keys" -> keystrokes(c, tr, mc, m, dt);
            case "armor" -> armor(c, tr, mc, m);
            case "potion" -> potions(c, tr, mc, m, editing);
            case "items" -> itemCounter(c, tr, mc, m);
            default -> { }
        }
    }

    // ---- общие рисовалки ----

    private static int bg(float al) {
        return Theme.a(Theme.BG, (LoyConfig.hudBg() ? LoyConfig.opacity() : 0.25f) * al);
    }

    private static void box(DrawContext c, TextRenderer tr, LoyModule m, String label, String value) {
        float al = m.anim;
        int w = Theme.width(tr, label) + Theme.width(tr, value) + 13;
        int h = 13;
        m.w = w;
        m.h = h;
        int x = m.x - (int) ((1f - al) * 10f);
        int y = m.y;
        Theme.rrect(c, x, y, w, h, bg(al));
        Theme.rrect(c, x, y + 2, 2, h - 4, Theme.a(Theme.accent(), al));
        boolean sh = LoyConfig.shadow();
        Theme.text(c, tr, label, x + 6, y + 3, Theme.a(Theme.accentLight(), al), sh);
        Theme.text(c, tr, value, x + 9 + Theme.width(tr, label), y + 3, Theme.a(Theme.TEXT, al), sh);
    }

    private static void key(DrawContext c, TextRenderer tr, int x, int y, int w, int h, String label, float press, float al) {
        int base = Theme.a(Theme.BG, (LoyConfig.hudBg() ? Math.max(0.5f, LoyConfig.opacity()) : 0.35f) * al);
        int col = Theme.lerp(base, Theme.a(Theme.accent(), 0.92f * al), press);
        Theme.rrect(c, x, y, w, h, col);
        if (!label.isEmpty()) {
            int tc = Theme.a(Theme.lerp(Theme.TEXT_DIM, Theme.TEXT, press), al);
            Theme.text(c, tr, label, x + w / 2 - Theme.width(tr, label) / 2, y + h / 2 - 4, tc, false);
        } else {
            int lc = Theme.a(Theme.lerp(Theme.TEXT_DIM, Theme.TEXT, press), al);
            c.fill(x + w / 2 - 10, y + h / 2, x + w / 2 + 10, y + h / 2 + 1, lc);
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
        key(c, tr, x + 20, y, 18, 18, "W", keyA[0], al);
        key(c, tr, x, y + 20, 18, 18, "A", keyA[1], al);
        key(c, tr, x + 20, y + 20, 18, 18, "S", keyA[2], al);
        key(c, tr, x + 40, y + 20, 18, 18, "D", keyA[3], al);
        int cy = 40;
        if (mouse) {
            key(c, tr, x, y + cy, 28, 16, "LMB", keyA[4], al);
            key(c, tr, x + 30, y + cy, 28, 16, "RMB", keyA[5], al);
            cy += 18;
        }
        if (space) {
            key(c, tr, x, y + cy, 58, 10, "", keyA[6], al);
            cy += 12;
        }
        m.w = 58;
        m.h = cy - 2;
    }

    private static void armor(DrawContext c, TextRenderer tr, MinecraftClient mc, LoyModule m) {
        boolean dur = m.s("durability").on(), vert = m.s("vertical").on();
        float al = m.anim;
        int x = m.x - (int) ((1f - al) * 10f), y = m.y;
        int cw = (dur && vert) ? 46 : 20;
        int ch = (!vert && dur) ? 28 : 18;
        for (int i = 0; i < 4; i++) {
            int cx = vert ? x : x + i * (cw + 2);
            int cy = vert ? y + i * (ch + 2) : y;
            Theme.rrect(c, cx, cy, cw, ch, bg(al));
            ItemStack st = mc.player.getEquippedStack(ARMOR[i]);
            if (st.isEmpty()) continue;
            if (al > 0.6f) c.drawItem(st, cx + 2, cy + 1);
            if (dur && st.isDamageable()) {
                int max = st.getMaxDamage();
                int pct = Math.max(0, (max - st.getDamage()) * 100 / Math.max(1, max));
                int col = pct > 50 ? 0xFFE8E8E8 : (pct > 25 ? 0xFFFFC857 : 0xFFFF5555);
                String s = pct + "%";
                int tx = vert ? cx + 21 : cx + cw / 2 - Theme.width(tr, s) / 2;
                int ty = vert ? cy + 5 : cy + 19;
                Theme.text(c, tr, s, tx, ty, Theme.a(col, al), LoyConfig.shadow());
            }
        }
        m.w = vert ? cw : 4 * cw + 6;
        m.h = vert ? 4 * ch + 6 : ch;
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
        int w = 0;
        for (String[] r : rows) w = Math.max(w, Theme.width(tr, r[0]) + Theme.width(tr, r[1]) + 18);
        int x = m.x - (int) ((1f - al) * 10f), y = m.y;
        boolean sh = LoyConfig.shadow();
        for (int i = 0; i < rows.size(); i++) {
            int ry = y + i * 14;
            Theme.rrect(c, x, ry, w, 13, bg(al));
            Theme.rrect(c, x, ry + 2, 2, 9, Theme.a(Theme.accent(), al));
            Theme.text(c, tr, rows.get(i)[0], x + 6, ry + 3, Theme.a(Theme.TEXT, al), sh);
            String t = rows.get(i)[1];
            Theme.text(c, tr, t, x + w - 5 - Theme.width(tr, t), ry + 3, Theme.a(Theme.accentLight(), al), sh);
        }
        m.w = w;
        m.h = rows.size() * 14 - 1;
    }

    private static void itemCounter(DrawContext c, TextRenderer tr, MinecraftClient mc, LoyModule m) {
        if (icons == null) {
            icons = new ItemStack[]{
                new ItemStack(Items.TOTEM_OF_UNDYING), new ItemStack(Items.GOLDEN_APPLE),
                new ItemStack(Items.ENDER_PEARL), new ItemStack(Items.END_CRYSTAL)};
        }
        String[] ids = {"totem", "gapple", "pearl", "crystal"};
        net.minecraft.item.Item[] items = {Items.TOTEM_OF_UNDYING, Items.GOLDEN_APPLE, Items.ENDER_PEARL, Items.END_CRYSTAL};
        int[] counts = new int[4];
        var inv = mc.player.getInventory();
        for (int i = 0; i < inv.size(); i++) {
            ItemStack st = inv.getStack(i);
            if (st.isEmpty()) continue;
            for (int k = 0; k < 4; k++) if (st.isOf(items[k])) counts[k] += st.getCount();
        }
        float al = m.anim;
        int x = m.x - (int) ((1f - al) * 10f), y = m.y;
        int cx = x;
        for (int k = 0; k < 4; k++) {
            if (!m.s(ids[k]).on()) continue;
            String s = String.valueOf(counts[k]);
            int w = 20 + Theme.width(tr, s) + 4;
            Theme.rrect(c, cx, y, w, 18, bg(al));
            if (al > 0.6f) c.drawItem(icons[k], cx + 2, y + 1);
            int col = counts[k] > 0 ? Theme.TEXT : Theme.TEXT_DIM;
            Theme.text(c, tr, s, cx + 21, y + 5, Theme.a(col, al), LoyConfig.shadow());
            cx += w + 3;
        }
        m.w = Math.max(20, cx - x - 3);
        m.h = 18;
    }

    // ------------------------------------------------------------------ crosshair

    public static void crosshair(DrawContext c) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!mc.options.getPerspective().isFirstPerson()) return;
        Window w = mc.getWindow();
        int cx = w.getScaledWidth() / 2, cy = w.getScaledHeight() / 2;
        LoyModule m = LoyModule.get("crosshair");
        int size = (int) m.s("size").value, gap = (int) m.s("gap").value, th = (int) m.s("thickness").value;
        int col = m.s("accent").on() ? Theme.accent() : 0xFFFFFFFF;
        int x0 = cx - th / 2, x1 = x0 + th, y0 = cy - th / 2, y1 = y0 + th;
        int shade = 0x99000000;

        // тень-обводка
        c.fill(x0 - 1, cy - gap - size - 1, x1 + 1, cy - gap + 1, shade);
        c.fill(x0 - 1, cy + gap - 1, x1 + 1, cy + gap + size + 1, shade);
        c.fill(cx - gap - size - 1, y0 - 1, cx - gap + 1, y1 + 1, shade);
        c.fill(cx + gap - 1, y0 - 1, cx + gap + size + 1, y1 + 1, shade);
        // линии
        c.fill(x0, cy - gap - size, x1, cy - gap, col);
        c.fill(x0, cy + gap, x1, cy + gap + size, col);
        c.fill(cx - gap - size, y0, cx - gap, y1, col);
        c.fill(cx + gap, y0, cx + gap + size, y1, col);
        if (m.s("dot").on()) {
            c.fill(x0 - 1, y0 - 1, x1 + 1, y1 + 1, shade);
            c.fill(x0, y0, x1, y1, col);
        }
    }
}
