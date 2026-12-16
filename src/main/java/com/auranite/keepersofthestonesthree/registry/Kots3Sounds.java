package com.auranite.keepersofthestonesthree.registry;

import com.auranite.keepersofthestonesthree.KeepersOfTheStonesIIIMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;

public class Kots3Sounds {
    public static final DeferredRegister<SoundEvent> REGISTRY = DeferredRegister.create(
            Registries.SOUND_EVENT, KeepersOfTheStonesIIIMod.MODID);
    public static final List<String> SONGS = List.of("ancient_mood", "hope", "call_of_the_past");
    public static final DeferredHolder<SoundEvent, SoundEvent> STONE_ACTIVATION =
            REGISTRY.register("stone_activation", SoundEvent::createVariableRangeEvent);
    public static final DeferredHolder<SoundEvent, SoundEvent> STONE_DEACTIVATION =
            REGISTRY.register("stone_deactivation", SoundEvent::createVariableRangeEvent);

    static {
        REGISTRY.register("ambient.biome.cursed_forest", SoundEvent::createVariableRangeEvent);
        REGISTRY.register("music.mystery_of_the_cursed_forest", SoundEvent::createVariableRangeEvent);
        for (String mob : List.of("cursed_knight", "cursed_squire")) {
            for (String sound : List.of("attack", "death", "walk", "hurt")) {
                REGISTRY.register(mob + "." + sound, SoundEvent::createVariableRangeEvent);
            }
        }
        for (String song : SONGS) {
            REGISTRY.register("record." + song, SoundEvent::createVariableRangeEvent);
        }
    }
}
