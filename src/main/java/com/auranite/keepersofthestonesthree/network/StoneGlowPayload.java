package com.auranite.keepersofthestonesthree.network;

import com.auranite.keepersofthestonesthree.KeepersOfTheStonesIIIMod;
import com.auranite.keepersofthestonesthree.equipment.client.StoneGlowClient;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.UUID;

/** Server-owned outline color for a player with an active elemental stone. */
public record StoneGlowPayload(UUID playerId, int color) implements CustomPacketPayload {
    public static final Type<StoneGlowPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(KeepersOfTheStonesIIIMod.MODID, "stone_glow"));
    public static final StreamCodec<FriendlyByteBuf, StoneGlowPayload> STREAM_CODEC =
            StreamCodec.ofMember(StoneGlowPayload::encode, StoneGlowPayload::new);

    private StoneGlowPayload(FriendlyByteBuf buffer) {
        this(buffer.readUUID(), buffer.readInt());
    }

    private void encode(FriendlyByteBuf buffer) {
        buffer.writeUUID(playerId);
        buffer.writeInt(color);
    }

    public void handle(IPayloadContext context) {
        context.enqueueWork(() -> StoneGlowClient.setColor(playerId, color));
    }

    @Override
    public Type<StoneGlowPayload> type() {
        return TYPE;
    }
}
