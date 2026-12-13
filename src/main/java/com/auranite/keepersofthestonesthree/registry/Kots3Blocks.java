package com.auranite.keepersofthestonesthree.registry;

import com.auranite.keepersofthestonesthree.materials.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.event.BlockEntityTypeAddBlocksEvent;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.registries.*;

import java.util.List;

public final class Kots3Blocks {
    public static final GameRules.Key<GameRules.BooleanValue> ONE_PLAYER_LIMIT_STONES = GameRules.register(
            "onePlayerLimitStones", GameRules.Category.PLAYER, GameRules.BooleanValue.create(false));
    public static final DeferredRegister.Blocks REGISTRY = DeferredRegister.createBlocks("kots");
    public static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, "kots");

    public static final DeferredBlock<DeviceBlock> GENERATOR = device("elemental_power_generator");
    public static final DeferredBlock<MaterialVault> ENERGIUM_VAULT = REGISTRY.register("energium_vault", () -> new MaterialVault("energium"));
    public static final DeferredBlock<MaterialVault> CURSED_VAULT = REGISTRY.register("cursed_vault", () -> new MaterialVault("cursed"));
    public static final DeferredBlock<DeviceBlock> BOX = device("keepers_box");
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BlockEntity>> DEVICE = ENTITIES.register("device",
            () -> BlockEntityType.Builder.<BlockEntity>of((pos, state) -> state.getBlock() instanceof MaterialVault vault
                    ? vault.legacyEntity(pos, state) : new DeviceEntity(pos, state), GENERATOR.get(), BOX.get()).build(null));

    public static void registerVaultBlocks(BlockEntityTypeAddBlocksEvent event) {
        event.modify(BlockEntityType.VAULT, ENERGIUM_VAULT.get(), CURSED_VAULT.get());
    }
    public static final DeferredBlock<LockBlock> CONTROLLER = REGISTRY.register("energium_controller", () -> new LockBlock(24, 5));
    public static final DeferredBlock<PortalPoint> BLUE = portal("blue_portal", 10);
    public static final DeferredBlock<PortalPoint> ORANGE = portal("orange_portal", 10);
    public static final DeferredBlock<PortalPoint> CURSED_PORTAL = portal("cursed_world_portal", 0);

    static {
        for (String id : List.of("depleted_energium", "energium", "amplifier", "copyrium")) {
            boolean lock = id.equals("energium");
            boolean glow = id.equals("amplifier");
            for (String prefix : List.of("", "deepslate_")) {
                REGISTRY.register(prefix + id + "_ore", () -> {
                    Properties properties = Properties.ofFullCopy(prefix.isEmpty() ? Blocks.DIAMOND_ORE : Blocks.DEEPSLATE_DIAMOND_ORE)
                            .lightLevel(state -> glow ? 2 : 0);
                    if (!lock) return new Block(properties);
                    return new Block(properties) {
                        @Override
                        protected void attack(BlockState state, Level level, BlockPos pos, Player player) {
                            PowerLock.apply(player, 100);
                        }

                        @Override
                        public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
                            PowerLock.apply(player, 100);
                            return super.playerWillDestroy(level, pos, state, player);
                        }
                    };
                });
            }
            for (String prefix : List.of("", "raw_")) {
                REGISTRY.register(prefix + id + "_block", () -> lock ? new LockBlock(8, prefix.isEmpty() ? 5 : 225)
                        : new Block(Properties.ofFullCopy(Blocks.IRON_BLOCK).lightLevel(state -> glow ? (prefix.isEmpty() ? 6 : 4) : 0)));
            }
        }
        for (String id : List.of("cursed_stone", "polished_cursed_stone", "cursed_stone_bricks", "cursed_stone_cracked_bricks")) {
            var base = REGISTRY.register(id, () -> new Block(stone()));
            REGISTRY.register(id + "_stairs", () -> new StairBlock(base.get().defaultBlockState(), stone()));
            REGISTRY.register(id + "_slab", () -> new SlabBlock(stone()));
            REGISTRY.register(id + "_wall", () -> new WallBlock(stone().forceSolidOn()));
        }
        REGISTRY.register("chiseled_cursed_stone", () -> new Block(stone()));
        REGISTRY.register("cursed_stone_pillar", () -> new RotatedPillarBlock(stone()));
        REGISTRY.register("cursed_ladder", () -> new LadderBlock(stone().noOcclusion()));
        REGISTRY.register("cursed_lamp", () -> new Block(stone().lightLevel(state -> 15)));
        REGISTRY.register("cursed_lantern", () -> new LanternBlock(Properties.ofFullCopy(Blocks.LANTERN).lightLevel(state -> 13)));
        for (String id : List.of("tears_flower", "freaking_parsnip_block")) {
            REGISTRY.register(id, WildPlant::new);
        }
    }

    private static Properties stone() {
        return Properties.ofFullCopy(Blocks.STONE).strength(2.5F, 3);
    }

    private static DeferredBlock<DeviceBlock> device(String id) {
        return REGISTRY.register(id, () -> new DeviceBlock(stone().noOcclusion()));
    }

    private static DeferredBlock<PortalPoint> portal(String id, int light) {
        return REGISTRY.register(id, () -> new PortalPoint(Properties.of().noCollission().noLootTable().lightLevel(state -> light)));
    }
}
