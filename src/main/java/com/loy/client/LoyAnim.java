package com.loy.client;

/** Мелкие помощники для плавных анимаций. */
public final class LoyAnim {
    private LoyAnim() {}

    /** Считает время между кадрами для одного потребителя (HUD, меню...). */
    public static final class Clock {
        private long last = -1;

        public float dt() {
            long now = System.nanoTime();
            if (last < 0) { last = now; return 0f; }
            float d = (now - last) / 1_000_000_000f;
            last = now;
            return Math.min(d, 0.1f);
        }
    }

    public static float clamp01(float v) { return v < 0f ? 0f : Math.min(v, 1f); }

    /** Экспоненциальное приближение к цели, не зависит от FPS. */
    public static float approach(float cur, float target, float rate, float dt) {
        return cur + (target - cur) * (1f - (float) Math.exp(-rate * dt));
    }

    public static float easeOut(float t) {
        t = clamp01(t);
        float u = 1f - t;
        return 1f - u * u * u;
    }
}
