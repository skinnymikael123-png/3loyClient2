package com.loy.client;

import java.util.Locale;

/** Настройка модуля: переключатель или ползунок. */
public final class Setting {
    public enum Kind { TOGGLE, SLIDER }

    public final String id;
    public final String name;
    public final Kind kind;
    public final float min, max, step, def;
    public float value;
    public float anim; // для плавного переключателя

    private Setting(String id, String name, Kind kind, float min, float max, float step, float def) {
        this.id = id; this.name = name; this.kind = kind;
        this.min = min; this.max = max; this.step = step; this.def = def;
        this.value = def;
        this.anim = (kind == Kind.TOGGLE && def > 0.5f) ? 1f : 0f;
    }

    public static Setting toggle(String id, String name, boolean def) {
        return new Setting(id, name, Kind.TOGGLE, 0f, 1f, 1f, def ? 1f : 0f);
    }

    public static Setting slider(String id, String name, float min, float max, float step, float def) {
        return new Setting(id, name, Kind.SLIDER, min, max, step, def);
    }

    public boolean on() { return value > 0.5f; }

    public void flip() { value = on() ? 0f : 1f; }

    public float fraction() { return (value - min) / (max - min); }

    public void setFromFraction(float f) {
        f = LoyAnim.clamp01(f);
        float v = min + (max - min) * f;
        v = Math.round(v / step) * step;
        value = Math.max(min, Math.min(max, v));
    }

    public String display() {
        return step >= 1f ? String.valueOf((int) value) : String.format(Locale.ROOT, "%.1f", value);
    }
}
