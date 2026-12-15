package com.loy.client;

import net.minecraft.client.MinecraftClient;

/** Состояние Free Look: пока зажата клавиша, камера крутится отдельно от персонажа. */
public final class FreeLook {
    private FreeLook() {}

    public static volatile boolean active;
    public static float yaw, pitch;

    public static void update(MinecraftClient mc) {
        boolean want = LoyModule.get("freelook").enabled && LoyClient.freeLookHeld()
                && mc.player != null && mc.currentScreen == null;
        if (want && !active) {
            yaw = mc.player.getYaw();
            pitch = mc.player.getPitch();
            active = true;
        } else if (!want && active) {
            active = false;
        }
    }

    /** Движение мыши в режиме Free Look (та же чувствительность, что у обычного поворота). */
    public static void rotate(double dx, double dy) {
        yaw += (float) dx * 0.15f;
        pitch = Math.max(-90f, Math.min(90f, pitch + (float) dy * 0.15f));
    }
}
