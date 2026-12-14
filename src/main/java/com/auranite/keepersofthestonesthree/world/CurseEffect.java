package com.auranite.keepersofthestonesthree.world;

import com.auranite.keepersofthestonesthree.network.CurseProgressPayload;
import com.auranite.keepersofthestonesthree.registry.Kots3Effects;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(modid = "kots")
public final class CurseEffect extends MobEffect {
    private static final String POINTS = "Kots3CursePoints";
    private static final int LIMIT = 1200;

    public CurseEffect() {
        super(MobEffectCategory.HARMFUL, 0x616172);
        addAttributeModifier(Attributes.ATTACK_SPEED, ResourceLocation.parse("kots:curse_speed"), -0.25, AttributeModifier.Operation.ADD_VALUE);
        addAttributeModifier(Attributes.ATTACK_DAMAGE, ResourceLocation.parse("kots:curse_damage"), -0.25, AttributeModifier.Operation.ADD_VALUE);
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return true;
    }

    @Override
    public boolean applyEffectTick(LivingEntity entity, int amplifier) {
        if (!(entity.level() instanceof ServerLevel level)) return true;
        var data = entity.getPersistentData();
        double previous = data.getDouble(POINTS);
        double points = previous >= LIMIT ? 0 : Math.min(LIMIT, previous + 1 + amplifier * 0.25);
        data.putDouble(POINTS, points);
        if (entity instanceof ServerPlayer player && percent(previous) != percent(points)) sync(player);
        if (points == 0) {
            level.sendParticles(Kots3Effects.CURSED_PORTAL.get(), entity.getX(), entity.getY(), entity.getZ(), 480, 1, 1, 1, 0.001);
            entity.hurt(entity.damageSources().source(DamageTypes.INDIRECT_MAGIC), 6);
        }
        return true;
    }

    private static int percent(double points) {
        return (int) (points * 100 / LIMIT);
    }

    private static void sync(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new CurseProgressPayload(percent(player.getPersistentData().getDouble(POINTS))));
    }

    @SubscribeEvent
    static void clonePlayer(PlayerEvent.Clone event) {
        if (!event.isWasDeath() && event.getOriginal().getPersistentData().contains(POINTS)) {
            event.getEntity().getPersistentData().putDouble(POINTS, event.getOriginal().getPersistentData().getDouble(POINTS));
        }
    }

    @SubscribeEvent
    static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) sync(player);
    }

    @SubscribeEvent
    static void respawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) sync(player);
    }

    @SubscribeEvent
    static void changedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) sync(player);
    }
}
