package com.auranite.keepersofthestonesthree.integration.abloom;

import com.auranite.abloom.handler.ElementalCombatListener;
import com.auranite.abloom.util.ElementType;
import com.auranite.abloom.util.IElementalType;
import com.auranite.keepersofthestonesthree.elements.earth.server.EarthStoneAbilityHandler;
import com.auranite.keepersofthestonesthree.elements.ether.server.EtherStoneAbilityHandler;
import com.auranite.keepersofthestonesthree.elements.fire.server.FireStoneAbilityHandler;
import com.auranite.keepersofthestonesthree.elements.water.server.WaterStoneAbilityHandler;
import com.auranite.keepersofthestonesthree.elements.wind.server.WindStoneAbilityHandler;
import com.auranite.keepersofthestonesthree.elements.ice.server.IceStoneAbilityHandler;
import com.auranite.keepersofthestonesthree.elements.lightning.server.LightningStoneAbilityHandler;
import com.auranite.keepersofthestonesthree.materials.PowerLock;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;

import java.util.function.Supplier;

public final class StoneCombatListener implements ElementalCombatListener {
    @Override
    public float aroundHit(Hit hit, float amount, Supplier<Float> next) {
        return LightningStoneAbilityHandler.trackHit(hit, () ->
                IceStoneAbilityHandler.trackFrozenHit(hit, () -> trackHit(hit, amount, next)));
    }

    private float trackHit(Hit hit, float amount, Supplier<Float> next) {
        if (hit.direct()) {
            return EarthStoneAbilityHandler.trackDirectDamage(hit.target(), hit.attacker(), () ->
                    EtherStoneAbilityHandler.trackDirectDamage(hit.target(), hit.type(), hit.attacker(), amount, next));
        }
        return EarthStoneAbilityHandler.trackWeaponDamage(hit.target(), hit.source(), () ->
                EtherStoneAbilityHandler.trackWeaponDamage(hit.target(), hit.source(), () -> {
                    EarthStoneAbilityHandler.recordStage(hit.stage());
                    WindStoneAbilityHandler.recordWeaponDamage(hit.target(), hit.source(), hit.type());
                    return next.get();
                }));
    }

    @Override
    public float modifyAmount(Hit hit, float damage) {
        if (!hit.direct()) return PowerLock.weaponDamage(hit.source(), damage);
        var attacker = hit.attacker();
        if (attacker == null) return damage;
        var target = hit.target();
        boolean ability = hit.type() == ElementType.FIRE && FireStoneAbilityHandler.isApplyingFlameTongue(target, attacker)
                || hit.type() == ElementType.WIND && WindStoneAbilityHandler.isApplyingWindGust(target, attacker)
                || hit.type() == ElementType.EARTH && EarthStoneAbilityHandler.isApplyingEarthquake(target, attacker)
                || hit.type() == ElementType.ETHER && EtherStoneAbilityHandler.isApplyingEtherStrike(target, attacker)
                || hit.type() == ElementType.ICE && IceStoneAbilityHandler.isApplyingFrostBeam(target, attacker)
                || hit.type() == ElementType.ELECTRIC && LightningStoneAbilityHandler.isApplyingDischarge(target, attacker);
        return ability ? PowerLock.stoneDamage(attacker, damage) : damage;
    }

    @Override
    public boolean forceShattered(Hit hit) {
        return hit.direct() ? EtherStoneAbilityHandler.isApplyingEtherStrike(hit.target(), hit.attacker())
                : EtherStoneAbilityHandler.prepareWeaponStrike(hit.target(), hit.type());
    }

    @Override
    public void onCriticalRoll(Hit hit, boolean critical, boolean doubleCritical) {
        EarthStoneAbilityHandler.recordCritical(hit.attacker(), critical);
        LightningStoneAbilityHandler.recordCritical(hit, doubleCritical);
    }

    @Override
    public MobEffectInstance modifyEffect(LivingEntity target, LivingEntity attacker, IElementalType type,
                                          MobEffectInstance effect) {
        return type == ElementType.WIND ? WindStoneAbilityHandler.extendWindswept(effect, attacker) : effect;
    }

    @Override
    public void onResonance(LivingEntity target, LivingEntity attacker, IElementalType type,
                            boolean shattered, boolean effectApplied) {
        if (type == ElementType.FIRE) FireStoneAbilityHandler.onFireResonance(attacker, target);
        if (type == ElementType.ICE) IceStoneAbilityHandler.onIceResonance(attacker, target);
        if (type == ElementType.ELECTRIC) LightningStoneAbilityHandler.onElectricResonance(attacker, target);
        if (type == ElementType.WATER) WaterStoneAbilityHandler.onWaterResonance(attacker, target);
        if (type == ElementType.ETHER) EtherStoneAbilityHandler.onEtherResonance(attacker, target);
        if (type == ElementType.EARTH && effectApplied) EarthStoneAbilityHandler.onStunApplied(attacker, target);
    }
}
