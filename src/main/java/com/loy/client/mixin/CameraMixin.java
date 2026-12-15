package com.loy.client.mixin;

import com.loy.client.FreeLook;
import net.minecraft.client.render.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** На время расчёта камеры игроку подставляются углы Free Look, камера орбитит как в обычном третьем лице. */
@Mixin(Camera.class)
public abstract class CameraMixin {
    @Inject(method = "update", at = @At("HEAD"))
    private void loy$swapIn(CallbackInfo ci) {
        FreeLook.swapIn();
    }

    @Inject(method = "update", at = @At("RETURN"))
    private void loy$swapOut(CallbackInfo ci) {
        FreeLook.swapOut();
    }
}
