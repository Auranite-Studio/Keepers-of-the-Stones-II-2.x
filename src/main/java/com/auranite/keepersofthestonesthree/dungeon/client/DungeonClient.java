package com.auranite.keepersofthestonesthree.dungeon.client;

import com.auranite.keepersofthestonesthree.dungeon.DungeonEntities;
import com.auranite.keepersofthestonesthree.dungeon.client.model.*;
import com.auranite.keepersofthestonesthree.dungeon.client.model.animations.*;
import com.auranite.keepersofthestonesthree.dungeon.entity.DungeonMob.Motion;
import com.auranite.keepersofthestonesthree.dungeon.entity.WatchMob.Pose;
import net.minecraft.client.animation.AnimationDefinition;
import java.util.Map;
import static java.util.Map.entry;
import com.auranite.keepersofthestonesthree.dungeon.client.particle.EnergiumGolemCoreAttackParticleParticle;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;

@EventBusSubscriber(modid = "kots", value = Dist.CLIENT)
public final class DungeonClient {
    private static Map<Motion, AnimationDefinition> keeperClips() {
        return Map.ofEntries(entry(Motion.IDLE, CursedKeeperAnimations.idle_ground),
                entry(Motion.WALK, CursedKeeperAnimations.walk), entry(Motion.RUN, CursedKeeperAnimations.run),
                entry(Motion.DORMANT, CursedKeeperAnimations.idle_no), entry(Motion.AWAKEN, CursedKeeperAnimations.aggro),
                entry(Motion.HOVER, CursedKeeperAnimations.idle), entry(Motion.SUMMON, CursedKeeperAnimations.summon_wave),
                entry(Motion.FALL, CursedKeeperAnimations.fall), entry(Motion.FIRE, CursedKeeperAnimations.firethrowing),
                entry(Motion.WIND, CursedKeeperAnimations.wind_shield), entry(Motion.EARTH, CursedKeeperAnimations.stalagmite_piercing),
                entry(Motion.WATER, CursedKeeperAnimations.water_healing));
    }

    private static Map<Motion, AnimationDefinition> golemClips() {
        return Map.of(Motion.IDLE, EnergiumGolemAnimations.idle, Motion.WALK, EnergiumGolemAnimations.walk,
                Motion.RUN, EnergiumGolemAnimations.walk, Motion.CORE, EnergiumGolemAnimations.shoot,
                Motion.SLAM, EnergiumGolemAnimations.attack, Motion.DEATH, EnergiumGolemAnimations.death);
    }

    private static Map<Motion, AnimationDefinition> knightClips() {
        return Map.of(Motion.IDLE, CursedKnightAnimations.idle, Motion.WALK, CursedKnightAnimations.walk,
                Motion.RUN, CursedKnightAnimations.sprint, Motion.BITE, CursedKnightAnimations.attack);
    }

    private static Map<Motion, AnimationDefinition> squireClips() {
        return Map.of(Motion.IDLE, CursedSquireAnimations.idle, Motion.WALK, CursedSquireAnimations.walk,
                Motion.RUN, CursedSquireAnimations.walk, Motion.BITE, CursedSquireAnimations.attack);
    }

    @SubscribeEvent
    static void layers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(DuskHoundModel.LAYER, DuskHoundModel::createBodyLayer);
        event.registerLayerDefinition(DuskStandardBearerModel.LAYER, DuskStandardBearerModel::createBodyLayer);
        event.registerLayerDefinition(DuskBellModel.LAYER, DuskBellModel::createBodyLayer);
        event.registerLayerDefinition(DuskLamplighterModel.LAYER, DuskLamplighterModel::createBodyLayer);
        event.registerLayerDefinition(CursedKeeperModel.LAYER, CursedKeeperModel::createBodyLayer);
        event.registerLayerDefinition(EnergiumGolemModel.LAYER, EnergiumGolemModel::createBodyLayer);
        event.registerLayerDefinition(CursedKnightModel.LAYER, CursedKnightModel::createBodyLayer);
        event.registerLayerDefinition(CursedSquireModel.LAYER, CursedSquireModel::createBodyLayer);
    }

    @SubscribeEvent
    static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(DungeonEntities.CURSED_HOUND.get(), context ->
                new WatchRenderer<>(context, DuskHoundModel.LAYER, 0.55F, Map.of(
                        Pose.IDLE, DuskHoundAnimations.idle, Pose.WALK, DuskHoundAnimations.walk,
                        Pose.RUN, DuskHoundAnimations.run, Pose.SNIFF, DuskHoundAnimations.sniff,
                        Pose.CROUCH, DuskHoundAnimations.crouch, Pose.POUNCE, DuskHoundAnimations.pounce,
                        Pose.SLIDE, DuskHoundAnimations.slide)));
        event.registerEntityRenderer(DungeonEntities.CURSED_STANDARD_BEARER.get(), context ->
                new WatchRenderer<>(context, DuskStandardBearerModel.LAYER, 0.55F, Map.of(
                        Pose.IDLE, DuskStandardBearerAnimations.idle, Pose.WALK, DuskStandardBearerAnimations.walk,
                        Pose.RUN, DuskStandardBearerAnimations.run, Pose.PLANT, DuskStandardBearerAnimations.plant,
                        Pose.RALLY, DuskStandardBearerAnimations.rally, Pose.FOLD, DuskStandardBearerAnimations.fold)));
        event.registerEntityRenderer(DungeonEntities.WANDERING_BELL.get(), context ->
                new WatchRenderer<>(context, DuskBellModel.LAYER, 0.45F, Map.of(Pose.IDLE, DuskBellAnimations.idle,
                        Pose.SWING, DuskBellAnimations.swing, Pose.RING, DuskBellAnimations.ring)));
        event.registerEntityRenderer(DungeonEntities.CURSED_LAMPLIGHTER.get(), context ->
                new WatchRenderer<>(context, DuskLamplighterModel.LAYER, 0.45F, Map.of(
                        Pose.IDLE, DuskLamplighterAnimations.idle, Pose.WALK, DuskLamplighterAnimations.walk,
                        Pose.INSPECT, DuskLamplighterAnimations.inspect, Pose.REFUSE, DuskLamplighterAnimations.refuse,
                        Pose.DUCK, DuskLamplighterAnimations.duck, Pose.STRIKE, DuskLamplighterAnimations.strike)));
        event.registerEntityRenderer(DungeonEntities.CURSED_KEEPER.get(), context ->
                new DungeonRenderer<>(context, CursedKeeperModel.LAYER, 0.5F, keeperClips()));
        event.registerEntityRenderer(DungeonEntities.ENERGIUM_GOLEM.get(), context ->
                new DungeonRenderer<>(context, EnergiumGolemModel.LAYER, 1.125F, golemClips()));
        event.registerEntityRenderer(DungeonEntities.CURSED_KNIGHT.get(), context ->
                new DungeonRenderer<>(context, CursedKnightModel.LAYER, 0.75F, knightClips()));
        event.registerEntityRenderer(DungeonEntities.CURSED_SQUIRE.get(), context ->
                new DungeonRenderer<>(context, CursedSquireModel.LAYER, 0.5F, squireClips()));
    }

    @SubscribeEvent
    static void particles(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(DungeonEntities.CORE.get(), EnergiumGolemCoreAttackParticleParticle::provider);
    }
}
