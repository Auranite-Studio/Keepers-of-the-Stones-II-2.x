package com.auranite.keepersofthestonesthree.bootstrap;

import com.auranite.keepersofthestonesthree.elements.earth.server.EarthStoneAbilityHandler;
import com.auranite.keepersofthestonesthree.elements.ether.server.EtherStoneAbilityHandler;
import com.auranite.keepersofthestonesthree.elements.fire.server.FireStoneAbilityHandler;
import com.auranite.keepersofthestonesthree.elements.water.server.WaterStoneAbilityHandler;
import com.auranite.keepersofthestonesthree.elements.wind.server.WindStoneAbilityHandler;
import com.auranite.keepersofthestonesthree.equipment.ElementalStoneCuriosHandler;
import net.neoforged.bus.api.IEventBus;

/** Wires server gameplay listeners in their established registration order. */
public final class StoneEventHandlers {
    private StoneEventHandlers() {}

    public static void register(IEventBus gameEventBus) {
        gameEventBus.register(new ElementalStoneCuriosHandler());
        gameEventBus.register(new FireStoneAbilityHandler());
        gameEventBus.register(new WindStoneAbilityHandler());
        gameEventBus.register(new EarthStoneAbilityHandler());
        gameEventBus.register(new WaterStoneAbilityHandler());
        gameEventBus.register(new EtherStoneAbilityHandler());
    }
}
