package com.auranite.keepersofthestonesthree.network;

import com.auranite.keepersofthestonesthree.KeepersOfTheStonesIIIMod;
import com.auranite.keepersofthestonesthree.animation.client.PlayerAnimations;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record PlayerAnimationPayload(int playerId, String animation, boolean override, boolean firstPerson)
        implements CustomPacketPayload {
    public static final Type<PlayerAnimationPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(
            KeepersOfTheStonesIIIMod.MODID, "play_player_animation"));
    public static final StreamCodec<RegistryFriendlyByteBuf, PlayerAnimationPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, PlayerAnimationPayload::playerId,
            ByteBufCodecs.STRING_UTF8, PlayerAnimationPayload::animation,
            ByteBufCodecs.BOOL, PlayerAnimationPayload::override,
            ByteBufCodecs.BOOL, PlayerAnimationPayload::firstPerson, PlayerAnimationPayload::new);

    @Override
    public Type<PlayerAnimationPayload> type() {
        return TYPE;
    }

    public static void play(ServerPlayer player, String animation, boolean override, boolean firstPerson) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player,
                new PlayerAnimationPayload(player.getId(), animation, override, firstPerson));
    }

    void handle(IPayloadContext context) {
        if (context.player().level().getEntity(playerId) instanceof Player player) {
            PlayerAnimations.play(player, animation, override, firstPerson);
        }
    }
}
