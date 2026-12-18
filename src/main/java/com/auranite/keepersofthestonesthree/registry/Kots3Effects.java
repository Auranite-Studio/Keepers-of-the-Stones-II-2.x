package com.auranite.keepersofthestonesthree.registry;

import com.auranite.keepersofthestonesthree.elements.fire.effect.BurnerEffect;
import com.auranite.keepersofthestonesthree.elements.ice.effect.DeepFreezeEffect;
import com.auranite.keepersofthestonesthree.elements.lightning.effect.CurrentConductorEffect;
import com.auranite.keepersofthestonesthree.world.CurseEffect;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;

import com.auranite.keepersofthestonesthree.KeepersOfTheStonesIIIMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.alchemy.Potion;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;

public class Kots3Effects {
    public static final DeferredRegister<MobEffect> REGISTRY = DeferredRegister.create(Registries.MOB_EFFECT, KeepersOfTheStonesIIIMod.MODID);
    public static final DeferredHolder<MobEffect, MobEffect> BURNER = REGISTRY.register("burner", BurnerEffect::new);
    public static final DeferredHolder<MobEffect, MobEffect> DEEP_FREEZE = REGISTRY.register("deep_freeze", DeepFreezeEffect::new);
    public static final DeferredHolder<MobEffect, MobEffect> CURRENT_CONDUCTOR = REGISTRY.register("current_conductor", CurrentConductorEffect::new);
    public static final DeferredHolder<MobEffect, MobEffect> LOCK = REGISTRY.register("power_lock", () -> new MobEffect(MobEffectCategory.HARMFUL, 0x557c91) {});
    public static final DeferredHolder<MobEffect, MobEffect> ISOLATION = REGISTRY.register("isolation", () -> new MobEffect(MobEffectCategory.BENEFICIAL, 0x819cb2) {});
    public static final DeferredHolder<MobEffect, CurseEffect> CURSE = REGISTRY.register("curse", CurseEffect::new);
    public static final DeferredRegister<ParticleType<?>> PARTICLES = DeferredRegister.create(Registries.PARTICLE_TYPE, "kots");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> CURSED_PORTAL = PARTICLES.register(
            "cursed_portal_particle", () -> new SimpleParticleType(false));
    public static final DeferredHolder<MobEffect, MobEffect> STAR_REGENERATION = REGISTRY.register("star_regeneration", () -> new MobEffect(MobEffectCategory.BENEFICIAL, 0xf1bf53) {});
    public static final DeferredRegister<Potion> POTIONS = DeferredRegister.create(Registries.POTION, "kots");
    public static final DeferredHolder<Potion, Potion> LOCK_POTION = POTIONS.register("power_lock_potion",
            () -> new Potion(new MobEffectInstance(LOCK, 3600)));
}
