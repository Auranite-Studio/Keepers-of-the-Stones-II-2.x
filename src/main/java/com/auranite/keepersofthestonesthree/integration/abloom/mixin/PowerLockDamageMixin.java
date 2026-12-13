package com.auranite.keepersofthestonesthree.integration.abloom.mixin;

import com.auranite.abloom.util.ElementType;
import com.auranite.abloom.util.IElementalType;
import com.auranite.keepersofthestonesthree.elements.earth.server.EarthStoneAbilityHandler;
import com.auranite.keepersofthestonesthree.elements.ether.server.EtherStoneAbilityHandler;
import com.auranite.keepersofthestonesthree.elements.fire.server.FireStoneAbilityHandler;
import com.auranite.keepersofthestonesthree.elements.wind.server.WindStoneAbilityHandler;
import com.auranite.keepersofthestonesthree.materials.PowerLock;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(targets = "com.auranite.abloom.handler.ElementDamageProcessor", remap = false)
public class PowerLockDamageMixin {
    // Abloom uses this critical hit result for both the displayed number and health loss.
    @ModifyArg(method = "doProcessLivingHurt", at = @At(value = "INVOKE", target =
            "Lcom/auranite/abloom/handler/CriticalHitCalculator;apply(Lnet/minecraft/world/entity/LivingEntity;FZ)Lcom/auranite/abloom/handler/CritResult;"), index = 1)
    private static float kots$applyPowerLock(float damage, @Local(argsOnly = true) DamageSource source) {
        return PowerLock.weaponDamage(source, damage);
    }

    @ModifyArg(method = "dealElementDamage", at = @At(value = "INVOKE", target =
            "Lcom/auranite/abloom/handler/CriticalHitCalculator;apply(Lnet/minecraft/world/entity/LivingEntity;FZ)Lcom/auranite/abloom/handler/CritResult;"), index = 1)
    private static float kots$applyAbilityPowerLock(float damage,
            @Local(argsOnly = true, ordinal = 0) Entity victim,
            @Local(argsOnly = true, ordinal = 1) Entity source,
            @Local(argsOnly = true) IElementalType type) {
        if (!(victim instanceof LivingEntity target) || !(source instanceof LivingEntity attacker)) return damage;
        boolean ability = type == ElementType.FIRE && FireStoneAbilityHandler.isApplyingFlameTongue(target, attacker)
                || type == ElementType.WIND && WindStoneAbilityHandler.isApplyingWindGust(target, attacker)
                || type == ElementType.EARTH && EarthStoneAbilityHandler.isApplyingEarthquake(target, attacker)
                || type == ElementType.ETHER && EtherStoneAbilityHandler.isApplyingEtherStrike(target, attacker);
        return ability ? PowerLock.stoneDamage(attacker, damage) : damage;
    }
}
