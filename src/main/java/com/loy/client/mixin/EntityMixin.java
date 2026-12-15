package com.loy.client.mixin;

import com.loy.client.FreeLook;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** В режиме Free Look мышь крутит камеру, а не самого игрока. */
@Mixin(Entity.class)
public abstract class EntityMixin {
    @Inject(method = "changeLookDirection", at = @At("HEAD"), cancellable = true)
    private void loy$freeLookMouse(double cursorDeltaX, double cursorDeltaY, CallbackInfo ci) {
        if (FreeLook.capture && (Object) this == MinecraftClient.getInstance().player) {
            FreeLook.rotate(cursorDeltaX, cursorDeltaY);
            ci.cancel();
        }
    }
}
