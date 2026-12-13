package com.auranite.keepersofthestonesthree.integration.minecraft.mixin;

import com.auranite.keepersofthestonesthree.animation.client.PlayerAnimations;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerModel.class)
public abstract class PlayerAnimationMixin {
    @Unique private boolean kots$animated;

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("HEAD"))
    private void kots$reset(LivingEntity entity, float swing, float amount, float age, float yaw, float pitch, CallbackInfo ci) {
        // Player models are shared between entities. Undo the previous frame before vanilla poses the next one.
        PlayerModel<?> model = (PlayerModel<?>) (Object) this;
        if (kots$animated) {
            model.head.resetPose();
            model.body.resetPose();
            model.leftArm.resetPose();
            model.rightArm.resetPose();
            model.leftLeg.resetPose();
            model.rightLeg.resetPose();
        }
        kots$animated = entity instanceof Player player && PlayerAnimations.current(player) != null;
        if (kots$animated) {
            model.attackTime = 0;
            model.crouching = false;
        }
    }

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void kots$pose(LivingEntity entity, float swing, float amount, float age, float yaw, float pitch, CallbackInfo ci) {
        if (kots$animated && entity instanceof Player player) {
            PlayerAnimations.current(player).apply((PlayerModel<?>) (Object) this, player, age - player.tickCount);
        }
    }
}
