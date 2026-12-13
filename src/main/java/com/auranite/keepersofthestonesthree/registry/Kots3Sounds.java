package com.auranite.keepersofthestonesthree.registry;

import com.auranite.keepersofthestonesthree.KeepersOfTheStonesIIIMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;

public class Kots3Sounds {
    public static final DeferredRegister<SoundEvent> REGISTRY = DeferredRegister.create(
            Registries.SOUND_EVENT, KeepersOfTheStonesIIIMod.MODID);
    public static final List<String> SONGS = List.of("ancient_mood", "hope", "call_of_the_past");

    static {
        for (String song : SONGS) {
            REGISTRY.register("record." + song, SoundEvent::createVariableRangeEvent);
        }
    }
}
