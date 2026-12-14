package com.auranite.keepersofthestonesthree.dungeon;

import com.auranite.keepersofthestonesthree.dungeon.entity.*;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.*;

public final class DungeonEntities {
    private static final DeferredRegister<EntityType<?>> TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, "kots");
    public static final DeferredHolder<EntityType<?>, EntityType<CursedHound>> CURSED_HOUND =
            mob("cursed_hound", CursedHound::new, MobCategory.MONSTER, 0.95F, 1.1F, 0.75F, 10);
    public static final DeferredHolder<EntityType<?>, EntityType<StandardBearer>> CURSED_STANDARD_BEARER =
            mob("cursed_standard_bearer", StandardBearer::new, MobCategory.MONSTER, 0.9F, 2.3F, 2, 10);
    public static final DeferredHolder<EntityType<?>, EntityType<WanderingBell>> WANDERING_BELL =
            mob("wandering_bell", WanderingBell::new, MobCategory.AMBIENT, 1.2F, 1.4F, 0.8F, 10);
    public static final DeferredHolder<EntityType<?>, EntityType<Lamplighter>> CURSED_LAMPLIGHTER =
            mob("cursed_lamplighter", Lamplighter::new, MobCategory.CREATURE, 0.8F, 1.8F, 1.45F, 10);
    private static final DeferredRegister<ParticleType<?>> PARTICLES = DeferredRegister.create(Registries.PARTICLE_TYPE, "kots");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> CORE = PARTICLES.register(
            "energium_golem_core_attack_particle", () -> new SimpleParticleType(false));
    public static final DeferredHolder<EntityType<?>, EntityType<CursedKeeperEntity>> CURSED_KEEPER =
            mob("cursed_keeper", CursedKeeperEntity::new, MobCategory.MONSTER, 0.9F, 2.1F, 1.8F, 256);
    public static final DeferredHolder<EntityType<?>, EntityType<EnergiumGolemEntity>> ENERGIUM_GOLEM =
            mob("energium_golem", EnergiumGolemEntity::new, MobCategory.MONSTER, 3.25F, 4.07F, 3.6F, 128);
    public static final DeferredHolder<EntityType<?>, EntityType<CursedKnightEntity>> CURSED_KNIGHT =
            mob("cursed_knight", CursedKnightEntity::new, MobCategory.AMBIENT, 1.5F, 2.7F, 2.3F, 64);
    public static final DeferredHolder<EntityType<?>, EntityType<CursedSquireEntity>> CURSED_SQUIRE =
            mob("cursed_squire", CursedSquireEntity::new, MobCategory.AMBIENT, 1, 1.72F, 1.35F, 32);

    private static <T extends Mob> DeferredHolder<EntityType<?>, EntityType<T>> mob(String name,
            EntityType.EntityFactory<T> factory, MobCategory category, float width, float height, float eyes, int tracking) {
        return TYPES.register(name, () -> EntityType.Builder.of(factory, category).fireImmune().sized(width, height)
                .eyeHeight(eyes).setTrackingRange(tracking).setUpdateInterval(3).setShouldReceiveVelocityUpdates(true).build("kots:" + name));
    }

    public static void register(IEventBus bus) {
        TYPES.register(bus);
        PARTICLES.register(bus);
        bus.addListener((RegisterSpawnPlacementsEvent event) -> {
            event.register(CURSED_HOUND.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    (type, level, reason, pos, random) -> level.getDifficulty() != net.minecraft.world.Difficulty.PEACEFUL
                            && Mob.checkMobSpawnRules(type, level, reason, pos, random), RegisterSpawnPlacementsEvent.Operation.REPLACE);
            event.register(CURSED_LAMPLIGHTER.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    Mob::checkMobSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
            event.register(CURSED_KNIGHT.get(), SpawnPlacementTypes.NO_RESTRICTIONS, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    Mob::checkMobSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
            event.register(CURSED_SQUIRE.get(), SpawnPlacementTypes.NO_RESTRICTIONS, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    Mob::checkMobSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        });
        bus.addListener((EntityAttributeCreationEvent event) -> {
            event.put(CURSED_HOUND.get(), WatchMob.attributes(32, 0.32, 7));
            event.put(CURSED_STANDARD_BEARER.get(), WatchMob.attributes(80, 0.26, 0));
            event.put(WANDERING_BELL.get(), WatchMob.attributes(24, 0, 0));
            event.put(CURSED_LAMPLIGHTER.get(), WatchMob.attributes(44, 0.25, 5));
            event.put(CURSED_KEEPER.get(), CursedKeeperEntity.createAttributes().build());
            event.put(ENERGIUM_GOLEM.get(), EnergiumGolemEntity.createAttributes().build());
            event.put(CURSED_KNIGHT.get(), CursedKnightEntity.createAttributes().build());
            event.put(CURSED_SQUIRE.get(), CursedSquireEntity.createAttributes().build());
        });
    }
}
