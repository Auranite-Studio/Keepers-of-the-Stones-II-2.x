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
    private static final DeferredRegister<ParticleType<?>> PARTICLES = DeferredRegister.create(Registries.PARTICLE_TYPE, "kots");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> CORE = PARTICLES.register(
            "energium_golem_core_attack_particle", () -> new SimpleParticleType(false));
    public static final DeferredHolder<EntityType<?>, EntityType<CursedKeeperEntity>> CURSED_KEEPER =
            mob("cursed_keeper", CursedKeeperEntity::new, MobCategory.MONSTER, 0.6F, 1.8F, 256);
    public static final DeferredHolder<EntityType<?>, EntityType<EnergiumGolemEntity>> ENERGIUM_GOLEM =
            mob("energium_golem", EnergiumGolemEntity::new, MobCategory.MONSTER, 2.25F, 2, 128);
    public static final DeferredHolder<EntityType<?>, EntityType<CursedKnightEntity>> CURSED_KNIGHT =
            mob("cursed_knight", CursedKnightEntity::new, MobCategory.AMBIENT, 1, 2, 64);
    public static final DeferredHolder<EntityType<?>, EntityType<CursedSquireEntity>> CURSED_SQUIRE =
            mob("cursed_squire", CursedSquireEntity::new, MobCategory.AMBIENT, 1, 1, 32);

    private static <T extends Mob> DeferredHolder<EntityType<?>, EntityType<T>> mob(String name,
            EntityType.EntityFactory<T> factory, MobCategory category, float width, float height, int tracking) {
        return TYPES.register(name, () -> EntityType.Builder.of(factory, category).fireImmune().sized(width, height)
                .setTrackingRange(tracking).setUpdateInterval(3).setShouldReceiveVelocityUpdates(true).build("kots:" + name));
    }

    public static void register(IEventBus bus) {
        TYPES.register(bus);
        PARTICLES.register(bus);
        bus.addListener((RegisterSpawnPlacementsEvent event) -> {
            event.register(CURSED_KNIGHT.get(), SpawnPlacementTypes.NO_RESTRICTIONS, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    Mob::checkMobSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
            event.register(CURSED_SQUIRE.get(), SpawnPlacementTypes.NO_RESTRICTIONS, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    Mob::checkMobSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        });
        bus.addListener((EntityAttributeCreationEvent event) -> {
            event.put(CURSED_KEEPER.get(), CursedKeeperEntity.createAttributes().build());
            event.put(ENERGIUM_GOLEM.get(), EnergiumGolemEntity.createAttributes().build());
            event.put(CURSED_KNIGHT.get(), CursedKnightEntity.createAttributes().build());
            event.put(CURSED_SQUIRE.get(), CursedSquireEntity.createAttributes().build());
        });
    }
}
