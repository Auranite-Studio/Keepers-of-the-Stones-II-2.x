package com.auranite.keepersofthestonesthree;

import com.auranite.keepersofthestonesthree.bootstrap.StoneEventHandlers;
import com.auranite.keepersofthestonesthree.dungeon.DungeonEntities;
import com.auranite.keepersofthestonesthree.network.StoneNetworking;
import com.auranite.keepersofthestonesthree.registry.Kots3Effects;
import com.auranite.keepersofthestonesthree.registry.Kots3Items;
import com.auranite.keepersofthestonesthree.registry.Kots3Sounds;
import com.auranite.keepersofthestonesthree.registry.Kots3Tabs;
import com.auranite.keepersofthestonesthree.registry.Kots3Blocks;
import com.auranite.keepersofthestonesthree.materials.PowerLock;
import com.auranite.keepersofthestonesthree.materials.PortalPoint;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;

/** Mod entry point: content registration and application wiring only. */
@Mod(KeepersOfTheStonesIIIMod.MODID)
public class KeepersOfTheStonesIIIMod {
    public static final String MODID = "kots";

    public KeepersOfTheStonesIIIMod(IEventBus modEventBus) {
        DungeonEntities.register(modEventBus);
        Kots3Blocks.REGISTRY.register(modEventBus);
        modEventBus.addListener(Kots3Blocks::registerVaultBlocks);
        Kots3Blocks.ENTITIES.register(modEventBus);
        Kots3Blocks.MENUS.register(modEventBus);
        Kots3Items.ARMOR.register(modEventBus);
        Kots3Effects.POTIONS.register(modEventBus);
        Kots3Effects.PARTICLES.register(modEventBus);
        NeoForge.EVENT_BUS.addListener(PowerLock::brew);
        NeoForge.EVENT_BUS.addListener(PowerLock::tick);
        NeoForge.EVENT_BUS.addListener(PortalPoint::recoverBelowWorld);
        NeoForge.EVENT_BUS.addListener(PowerLock::criticalHit);
        Kots3Sounds.REGISTRY.register(modEventBus);
        Kots3Items.REGISTRY.register(modEventBus);
        Kots3Tabs.REGISTRY.register(modEventBus);
        Kots3Effects.REGISTRY.register(modEventBus);
        modEventBus.addListener(StoneNetworking::register);
        StoneEventHandlers.register(NeoForge.EVENT_BUS);
    }
}
