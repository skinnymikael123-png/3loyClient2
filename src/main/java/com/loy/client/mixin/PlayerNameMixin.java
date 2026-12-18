package com.loy.client.mixin;

import com.loy.client.Badges;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Значок рядом с ником над головой игрока. */
@Mixin(PlayerEntity.class)
public abstract class PlayerNameMixin {
    @Inject(method = "getDisplayName", at = @At("RETURN"), cancellable = true)
    private void loy$badge(CallbackInfoReturnable<Text> cir) {
        if ((Object) this == MinecraftClient.getInstance().player) return;
        cir.setReturnValue(Badges.decorate(cir.getReturnValue()));
    }
}
