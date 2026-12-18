package com.auranite.keepersofthestonesthree.network;

import com.auranite.keepersofthestonesthree.KeepersOfTheStonesIIIMod;
import com.auranite.keepersofthestonesthree.elements.earth.network.SyncCrushingPayload;
import com.auranite.keepersofthestonesthree.elements.ether.network.SyncEtherEnergyPayload;
import com.auranite.keepersofthestonesthree.elements.fire.network.SyncFlamePointsPayload;
import com.auranite.keepersofthestonesthree.elements.water.network.SyncPureWaterPayload;
import com.auranite.keepersofthestonesthree.elements.ice.network.SyncIceStatePayload;
import com.auranite.keepersofthestonesthree.elements.lightning.network.SyncLightningStatePayload;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/** Registers server-owned stone state updates. Payload identifiers are part of the wire contract. */
public final class StoneNetworking {
    private StoneNetworking() {}

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(KeepersOfTheStonesIIIMod.MODID);
        registrar.playToClient(SyncLightningStatePayload.TYPE, SyncLightningStatePayload.STREAM_CODEC,
                (payload, context) -> payload.handle(context));
        registrar.playToClient(SyncIceStatePayload.TYPE, SyncIceStatePayload.STREAM_CODEC,
                (payload, context) -> payload.handle(context));
        registrar.playToClient(StoneGlowPayload.TYPE, StoneGlowPayload.STREAM_CODEC,
                (payload, context) -> payload.handle(context));
        registrar.playToClient(PlayerAnimationPayload.TYPE, PlayerAnimationPayload.CODEC, PlayerAnimationPayload::handle);
        registrar.playToClient(CurseProgressPayload.TYPE, CurseProgressPayload.CODEC, CurseProgressPayload::handle);
        registrar.playToClient(SyncFlamePointsPayload.TYPE, SyncFlamePointsPayload.STREAM_CODEC,
                (payload, context) -> payload.handle(context));
        registrar.playToClient(SyncCrushingPayload.TYPE, SyncCrushingPayload.STREAM_CODEC,
                (payload, context) -> payload.handle(context));
        registrar.playToClient(SyncPureWaterPayload.TYPE, SyncPureWaterPayload.STREAM_CODEC,
                (payload, context) -> payload.handle(context));
        registrar.playToClient(SyncEtherEnergyPayload.TYPE, SyncEtherEnergyPayload.STREAM_CODEC,
                (payload, context) -> payload.handle(context));
    }
}
