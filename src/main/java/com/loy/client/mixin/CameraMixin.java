package com.loy.client.mixin;

import com.loy.client.FreeLook;
import net.minecraft.client.render.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** После обычного расчёта камеры подменяет её поворот на свободный (Free Look). */
@Mixin(Camera.class)
public abstract class CameraMixin {
    @Shadow
    protected abstract void setRotation(float yaw, float pitch);

    @Inject(method = "update", at = @At("TAIL"))
    private void loy$freeLook(CallbackInfo ci) {
        if (FreeLook.active) {
            this.setRotation(FreeLook.yaw, FreeLook.pitch);
        }
    }
}
