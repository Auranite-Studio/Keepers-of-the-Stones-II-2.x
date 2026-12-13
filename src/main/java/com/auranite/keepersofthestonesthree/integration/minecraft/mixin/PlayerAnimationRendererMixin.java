package com.auranite.keepersofthestonesthree.integration.minecraft.mixin;

import com.auranite.keepersofthestonesthree.animation.client.PlayerAnimations;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerRenderer.class)
public abstract class PlayerAnimationRendererMixin {
    @Inject(method = "setupRotations(Lnet/minecraft/client/player/AbstractClientPlayer;Lcom/mojang/blaze3d/vertex/PoseStack;FFFF)V",
            at = @At("RETURN"))
    private void kots$rotate(AbstractClientPlayer player, PoseStack pose, float age, float yaw, float partialTick,
                             float scale, CallbackInfo ci) {
        var playback = PlayerAnimations.current(player);
        if (playback != null) playback.applyRoot(pose, player, partialTick);
    }
}
