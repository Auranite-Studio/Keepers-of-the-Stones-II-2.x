package com.auranite.keepersofthestonesthree;

import com.auranite.keepersofthestonesthree.bootstrap.StoneEventHandlers;
import com.auranite.keepersofthestonesthree.network.StoneNetworking;
import com.auranite.keepersofthestonesthree.registry.Kots3Effects;
import com.auranite.keepersofthestonesthree.registry.Kots3Items;
import com.auranite.keepersofthestonesthree.registry.Kots3Tabs;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;

/** Mod entry point: content registration and application wiring only. */
@Mod(KeepersOfTheStonesIIIMod.MODID)
public class KeepersOfTheStonesIIIMod {
    public static final String MODID = "kots";

    public KeepersOfTheStonesIIIMod(IEventBus modEventBus) {
        Kots3Items.REGISTRY.register(modEventBus);
        Kots3Tabs.REGISTRY.register(modEventBus);
        Kots3Effects.REGISTRY.register(modEventBus);
        modEventBus.addListener(StoneNetworking::register);
        StoneEventHandlers.register(NeoForge.EVENT_BUS);
    }
}
