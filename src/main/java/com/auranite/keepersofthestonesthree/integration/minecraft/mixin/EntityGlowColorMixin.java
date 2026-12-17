package com.auranite.keepersofthestonesthree.integration.minecraft.mixin;

import com.auranite.keepersofthestonesthree.equipment.client.StoneGlowClient;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class EntityGlowColorMixin {
    @Inject(method = "getTeamColor()I", at = @At("HEAD"), cancellable = true)
    private void kots$stoneGlowColor(CallbackInfoReturnable<Integer> cir) {
        Entity self = (Entity) (Object) this;
        if (self.level() != null && self.level().isClientSide && self instanceof Player) {
            Integer color = StoneGlowClient.color(self.getUUID(), self.isCurrentlyGlowing());
            if (color != null) cir.setReturnValue(color);
        }
    }
}
