package com.loy.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;

/** Отрисовка включённых модулей в левом верхнем углу. */
public final class LoyHud {
    private LoyHud() {}

    private static final ArrayDeque<Long> clicks = new ArrayDeque<>();
    private static boolean wasDown;
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    public static void tick(MinecraftClient mc) {
        if (mc.getWindow() == null) return;
        boolean down = org.lwjgl.glfw.GLFW.glfwGetMouseButton(
                mc.getWindow().getHandle(), org.lwjgl.glfw.GLFW.GLFW_MOUSE_BUTTON_LEFT) == 1;
        if (down && !wasDown && mc.currentScreen == null) clicks.add(System.currentTimeMillis());
        wasDown = down;
        long now = System.currentTimeMillis();
        while (!clicks.isEmpty() && now - clicks.peekFirst() > 1000) clicks.pollFirst();
    }

    public static void render(DrawContext c) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!LoyConfig.showHud || mc.player == null || mc.options.hudHidden) return;
        TextRenderer tr = mc.textRenderer;

        int x = 4, y = 4;
        if (LoyModule.get("fps").enabled)    y = line(c, tr, x, y, "FPS: " + mc.getCurrentFps());
        if (LoyModule.get("coords").enabled) y = line(c, tr, x, y, String.format("XYZ: %d %d %d",
                (int) Math.floor(mc.player.getX()), (int) Math.floor(mc.player.getY()), (int) Math.floor(mc.player.getZ())));
        if (LoyModule.get("cps").enabled)    y = line(c, tr, x, y, "CPS: " + clicks.size());
        if (LoyModule.get("clock").enabled)  y = line(c, tr, x, y, LocalTime.now().format(TIME));
        if (LoyModule.get("ping").enabled) {
            int ping = 0;
            if (mc.getNetworkHandler() != null) {
                PlayerListEntry e = mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
                if (e != null) ping = e.getLatency();
            }
            y = line(c, tr, x, y, "Ping: " + ping + " ms");
        }
        if (LoyModule.get("keys").enabled) keystrokes(c, tr, x, y + 2);
    }

    private static int line(DrawContext c, TextRenderer tr, int x, int y, String s) {
        int w = tr.getWidth(s);
        c.fill(x, y, x + w + 6, y + 11, 0x99000000);
        c.fill(x, y, x + 1, y + 11, Theme.ACCENT);
        c.drawText(tr, s, x + 4, y + 2, Theme.TEXT, LoyConfig.textShadow);
        return y + 13;
    }

    private static void keystrokes(DrawContext c, TextRenderer tr, int x, int y) {
        MinecraftClient mc = MinecraftClient.getInstance();
        key(c, tr, x + 15, y,      "W", mc.options.forwardKey.isPressed());
        key(c, tr, x,      y + 15, "A", mc.options.leftKey.isPressed());
        key(c, tr, x + 15, y + 15, "S", mc.options.backKey.isPressed());
        key(c, tr, x + 30, y + 15, "D", mc.options.rightKey.isPressed());
    }

    private static void key(DrawContext c, TextRenderer tr, int x, int y, String s, boolean on) {
        c.fill(x, y, x + 14, y + 14, on ? Theme.ACCENT : 0x99000000);
        c.drawText(tr, s, x + 7 - tr.getWidth(s) / 2, y + 3, Theme.TEXT, false);
    }
}
