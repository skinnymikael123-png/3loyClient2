package com.loy.client;

import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.text.TextColor;

/** Значок «играет с 3loy Visuals» перед ником. */
public final class Badges {
    private Badges() {}

    public static Text decorate(Text name) {
        if (name == null || !Telemetry.isMate(name.getString())) return name;
        return Text.literal("\u2726 ")
                .setStyle(Style.EMPTY.withColor(TextColor.fromRgb(Theme.accent() & 0xFFFFFF)))
                .append(name);
    }
}
