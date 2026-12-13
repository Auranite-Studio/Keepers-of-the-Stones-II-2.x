package com.auranite.keepersofthestonesthree.elements.ether.network;

import com.auranite.keepersofthestonesthree.elements.ether.state.EtherStoneState;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SyncEtherEnergyPayload(boolean stoneActive, int energy, boolean strikeArmed) implements CustomPacketPayload {
    public static final String CLIENT_TAG = "Kots3ClientEtherEnergy";
    public static final String CLIENT_ARMED_TAG = "Kots3ClientEtherStrikeArmed";
    public static final Type<SyncEtherEnergyPayload> TYPE = new Type<>(ResourceLocation.parse("kots:sync_ether_energy"));
    public static final StreamCodec<FriendlyByteBuf, SyncEtherEnergyPayload> STREAM_CODEC =
            StreamCodec.ofMember(SyncEtherEnergyPayload::encode, SyncEtherEnergyPayload::new);

    private SyncEtherEnergyPayload(FriendlyByteBuf buffer) {
        this(buffer.readBoolean(), buffer.readVarInt(), buffer.readBoolean());
    }

    private void encode(FriendlyByteBuf buffer) {
        buffer.writeBoolean(stoneActive);
        buffer.writeVarInt(energy);
        buffer.writeBoolean(strikeArmed);
    }

    public void handle(IPayloadContext context) {
        context.enqueueWork(() -> {
            CompoundTag data = context.player().getPersistentData();
            if (stoneActive) {
                data.putInt(CLIENT_TAG, Math.clamp(energy, 0, EtherStoneState.MAX_ENERGY));
                data.putBoolean(CLIENT_ARMED_TAG, strikeArmed);
            } else {
                data.remove(CLIENT_TAG);
                data.remove(CLIENT_ARMED_TAG);
            }
        });
    }

    @Override
    public Type<SyncEtherEnergyPayload> type() {
        return TYPE;
    }
}
