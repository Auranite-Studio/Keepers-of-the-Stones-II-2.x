package com.auranite.keepersofthestonesthree.integration.abloom.mixin.ether;

import com.auranite.abloom.util.IElementalType;
import com.auranite.keepersofthestonesthree.elements.ether.server.EtherStoneAbilityHandler;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(targets = "com.auranite.abloom.handler.ElementDamageProcessor", remap = false)
public class EtherDamageMixin {
    @WrapMethod(method = "doProcessLivingHurt")
    private static float kots$trackEtherHit(LivingEntity target, DamageSource source, float damage, Operation<Float> original) {
        return EtherStoneAbilityHandler.trackWeaponDamage(target, source, () -> original.call(target, source, damage));
    }

    @WrapMethod(method = "dealElementDamage")
    private static void kots$trackDirectEtherHit(Entity target, IElementalType type, float damage, float accumulation,
                                                Entity attacker, boolean bypassKnockback, Operation<Void> original) {
        EtherStoneAbilityHandler.trackDirectDamage(target, type, attacker, damage,
                () -> original.call(target, type, damage, accumulation, attacker, bypassKnockback));
    }

    @WrapOperation(method = "doProcessLivingHurt", at = @At(value = "INVOKE", target =
            "Lcom/auranite/abloom/handler/ResonanceHandler;tryTriggerWindswept(Lnet/minecraft/world/entity/LivingEntity;Lcom/auranite/abloom/util/IElementalType;Z)Z"))
    private static boolean kots$forceShatteredEther(LivingEntity target, IElementalType type, boolean windswept,
                                                   Operation<Boolean> original) {
        return EtherStoneAbilityHandler.prepareWeaponStrike(target, type) || original.call(target, type, windswept);
    }

    @WrapOperation(method = "dealElementDamage", at = @At(value = "INVOKE", target =
            "Lcom/auranite/abloom/handler/ElementDamageAttributes;applyDamageModifiers(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/LivingEntity;Lcom/auranite/abloom/util/IElementalType;FF)F"))
    private static float kots$applyDirectShatteredEther(LivingEntity target, LivingEntity attacker, IElementalType type,
                                                       float damage, float resistance, Operation<Float> original) {
        return EtherStoneAbilityHandler.applyDirectStrike(target, attacker, type,
                original.call(target, attacker, type, damage, resistance));
    }

    @WrapOperation(method = "dealElementDamage", at = @At(value = "INVOKE", target =
            "Lcom/auranite/abloom/handler/ResonanceAccumulator;getDirectPoints(Lnet/minecraft/world/entity/LivingEntity;FF)I"))
    private static int kots$preserveEtherRP(LivingEntity target, float accumulation, float resistance, Operation<Integer> original) {
        return EtherStoneAbilityHandler.isApplyingEtherStrike() ? 0 : original.call(target, accumulation, resistance);
    }

    @ModifyArg(method = "dealElementDamage", at = @At(value = "INVOKE", target =
            "Lcom/auranite/abloom/handler/CriticalHitCalculator;apply(Lnet/minecraft/world/entity/LivingEntity;FZ)Lcom/auranite/abloom/handler/CritResult;"), index = 2)
    private static boolean kots$keepShatteredCriticalRules(boolean resonance) {
        return resonance || EtherStoneAbilityHandler.isApplyingEtherStrike();
    }
}
