package com.loy.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.Perspective;
import net.minecraft.entity.player.PlayerEntity;

/**
 * Free Look: пока зажата клавиша, мышь крутит камеру вокруг игрока, а сам игрок смотрит и идёт как раньше.
 * Камера считается стандартным кодом игры: на время расчёта камеры игроку подставляются углы обзора.
 */
public final class FreeLook {
    private FreeLook() {}

    /** Камера переопределена (идёт обзор или плавный возврат). */
    public static volatile boolean active;
    /** Мышь сейчас крутит камеру, а не игрока. */
    public static volatile boolean capture;
    public static float yaw, pitch;

    private static final LoyAnim.Clock CLOCK = new LoyAnim.Clock();
    private static Perspective saved;
    private static boolean changedPerspective;

    // настоящие углы игрока на время расчёта камеры
    private static float sYaw, sPrevYaw, sPitch, sPrevPitch;
    private static boolean swapped;

    private static float wrap(float deg) { return ((deg + 540f) % 360f) - 180f; }

    public static void update(MinecraftClient mc) {
        float dt = CLOCK.dt();
        LoyModule m = LoyModule.get("freelook");
        boolean want = m.enabled && LoyClient.freeLookHeld() && mc.player != null && mc.currentScreen == null;

        if (want) {
            if (!active) {
                yaw = mc.player.getYaw();
                pitch = mc.player.getPitch();
                active = true;
                if (m.s("third").on()) {
                    saved = mc.options.getPerspective();
                    if (saved.isFirstPerson()) {
                        mc.options.setPerspective(Perspective.THIRD_PERSON_BACK);
                        changedPerspective = true;
                    }
                }
            }
            capture = true;
        } else if (active) {
            capture = false;
            if (mc.player == null || !m.s("smooth").on()) {
                finish(mc);
            } else {
                float k = 1f - (float) Math.exp(-14f * dt);
                float dy = wrap(mc.player.getYaw() - yaw);
                float dp = mc.player.getPitch() - pitch;
                yaw += dy * k;
                pitch += dp * k;
                if (Math.abs(dy) < 0.6f && Math.abs(dp) < 0.6f) finish(mc);
            }
        }
    }

    private static void finish(MinecraftClient mc) {
        active = false;
        capture = false;
        if (changedPerspective && saved != null) mc.options.setPerspective(saved);
        changedPerspective = false;
        saved = null;
    }

    /** Движение мыши в режиме обзора (та же чувствительность, что у обычного поворота). */
    public static void rotate(double dx, double dy) {
        yaw += (float) dx * 0.15f;
        pitch = Math.max(-90f, Math.min(90f, pitch + (float) dy * 0.15f));
    }

    /** Вызывается в начале расчёта камеры: подставляем игроку углы обзора. */
    public static void swapIn() {
        swapped = false;
        if (!active) return;
        PlayerEntity p = MinecraftClient.getInstance().player;
        if (p == null) return;
        sYaw = p.getYaw();
        sPrevYaw = p.prevYaw;
        sPitch = p.getPitch();
        sPrevPitch = p.prevPitch;
        p.setYaw(yaw);
        p.prevYaw = yaw;
        p.setPitch(pitch);
        p.prevPitch = pitch;
        swapped = true;
    }

    /** В конце расчёта камеры возвращаем настоящие углы. */
    public static void swapOut() {
        if (!swapped) return;
        swapped = false;
        PlayerEntity p = MinecraftClient.getInstance().player;
        if (p == null) return;
        p.setYaw(sYaw);
        p.prevYaw = sPrevYaw;
        p.setPitch(sPitch);
        p.prevPitch = sPrevPitch;
    }
}
