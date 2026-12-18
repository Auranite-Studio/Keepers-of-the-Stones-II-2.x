package com.auranite.keepersofthestonesthree.elements.lightning.network;

import com.auranite.keepersofthestonesthree.elements.lightning.state.LightningStoneState;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SyncLightningStatePayload(boolean stoneActive, int charge) implements CustomPacketPayload {
    public static final String CLIENT_TAG = "Kots3ClientLightningCharge";
    public static final Type<SyncLightningStatePayload> TYPE = new Type<>(ResourceLocation.parse("kots:sync_lightning_state"));
    public static final StreamCodec<FriendlyByteBuf, SyncLightningStatePayload> STREAM_CODEC =
            StreamCodec.ofMember(SyncLightningStatePayload::encode, SyncLightningStatePayload::new);

    private SyncLightningStatePayload(FriendlyByteBuf buffer) {
        this(buffer.readBoolean(), buffer.readVarInt());
    }

    private void encode(FriendlyByteBuf buffer) {
        buffer.writeBoolean(stoneActive);
        buffer.writeVarInt(charge);
    }

    public void handle(IPayloadContext context) {
        context.enqueueWork(() -> {
            CompoundTag data = context.player().getPersistentData();
            if (stoneActive) data.putInt(CLIENT_TAG, Math.clamp(charge, 0, LightningStoneState.MAX_CHARGE));
            else data.remove(CLIENT_TAG);
        });
    }

    @Override
    public Type<SyncLightningStatePayload> type() { return TYPE; }
}
