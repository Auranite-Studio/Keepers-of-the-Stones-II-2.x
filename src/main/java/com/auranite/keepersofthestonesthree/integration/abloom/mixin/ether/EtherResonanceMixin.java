package com.auranite.keepersofthestonesthree.integration.abloom.mixin.ether;

import com.auranite.abloom.util.ElementType;
import com.auranite.abloom.util.IElementalType;
import com.auranite.keepersofthestonesthree.elements.ether.server.EtherStoneAbilityHandler;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "com.auranite.abloom.handler.ResonanceHandler", remap = false)
public class EtherResonanceMixin {
    @Inject(method = {"applyThreshold", "triggerShattered"}, at = @At("RETURN"))
    private static void kots$restoreEtherEnergy(LivingEntity target, IElementalType type, float damage,
                                               float frequency, LivingEntity attacker, CallbackInfoReturnable<Float> cir) {
        if (type == ElementType.ETHER && target != null && !target.level().isClientSide) {
            EtherStoneAbilityHandler.onEtherResonance(attacker, target);
        }
    }
}
