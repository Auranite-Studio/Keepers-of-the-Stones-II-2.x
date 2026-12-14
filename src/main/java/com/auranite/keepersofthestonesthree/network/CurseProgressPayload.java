package com.auranite.keepersofthestonesthree.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record CurseProgressPayload(int percent) implements CustomPacketPayload {
    public static final String CLIENT_TAG = "Kots3ClientCursePercent";
    public static final Type<CurseProgressPayload> TYPE = new Type<>(ResourceLocation.parse("kots:curse_progress"));
    public static final StreamCodec<FriendlyByteBuf, CurseProgressPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, CurseProgressPayload::percent, CurseProgressPayload::new);

    public void handle(IPayloadContext context) {
        context.enqueueWork(() -> context.player().getPersistentData().putInt(CLIENT_TAG, Math.clamp(percent, 0, 100)));
    }

    @Override public Type<CurseProgressPayload> type() { return TYPE; }
}
