package com.auranite.keepersofthestonesthree.registry;

import com.auranite.keepersofthestonesthree.elements.fire.effect.BurnerEffect;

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
    public static final DeferredHolder<MobEffect, MobEffect> LOCK = REGISTRY.register("power_lock", () -> new MobEffect(MobEffectCategory.HARMFUL, 0x557c91) {});
    public static final DeferredHolder<MobEffect, MobEffect> ISOLATION = REGISTRY.register("isolation", () -> new MobEffect(MobEffectCategory.BENEFICIAL, 0x819cb2) {});
    public static final DeferredHolder<MobEffect, MobEffect> CURSE = REGISTRY.register("curse", () -> new MobEffect(MobEffectCategory.HARMFUL, 0x784b8f) {});
    public static final DeferredHolder<MobEffect, MobEffect> STAR_REGENERATION = REGISTRY.register("star_regeneration", () -> new MobEffect(MobEffectCategory.BENEFICIAL, 0xf1bf53) {});
    public static final DeferredRegister<Potion> POTIONS = DeferredRegister.create(Registries.POTION, "kots");
    public static final DeferredHolder<Potion, Potion> LOCK_POTION = POTIONS.register("power_lock_potion",
            () -> new Potion(new MobEffectInstance(LOCK, 3600)));
}
