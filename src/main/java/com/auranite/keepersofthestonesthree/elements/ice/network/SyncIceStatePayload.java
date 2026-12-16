package com.auranite.keepersofthestonesthree.elements.ice.network;

import com.auranite.keepersofthestonesthree.elements.ice.state.IceStoneState;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SyncIceStatePayload(boolean stoneActive, int freezePoints) implements CustomPacketPayload {
    public static final String CLIENT_TAG = "Kots3ClientIceFreezePoints";
    public static final Type<SyncIceStatePayload> TYPE = new Type<>(ResourceLocation.parse("kots:sync_ice_state"));
    public static final StreamCodec<FriendlyByteBuf, SyncIceStatePayload> STREAM_CODEC =
            StreamCodec.ofMember(SyncIceStatePayload::encode, SyncIceStatePayload::new);

    private SyncIceStatePayload(FriendlyByteBuf buffer) {
        this(buffer.readBoolean(), buffer.readVarInt());
    }

    private void encode(FriendlyByteBuf buffer) {
        buffer.writeBoolean(stoneActive);
        buffer.writeVarInt(freezePoints);
    }

    public void handle(IPayloadContext context) {
        context.enqueueWork(() -> {
            CompoundTag data = context.player().getPersistentData();
            if (stoneActive) data.putInt(CLIENT_TAG, Math.clamp(freezePoints, 0, IceStoneState.MAX_FREEZE_POINTS));
            else data.remove(CLIENT_TAG);
        });
    }

    @Override
    public Type<SyncIceStatePayload> type() { return TYPE; }
}
