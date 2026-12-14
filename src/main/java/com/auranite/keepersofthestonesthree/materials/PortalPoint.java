package com.auranite.keepersofthestonesthree.materials;

import com.auranite.keepersofthestonesthree.registry.Kots3Blocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

import java.util.List;
import java.util.Optional;
import java.util.Set;

public final class PortalPoint extends Block {
    private static final String RETURN_PORTAL = "Kots3ReturnPortal";
    public static final ResourceKey<Level> CURSED = ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse("kots:cursed_world"));

    public PortalPoint(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_AXIS, Direction.Axis.X));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.HORIZONTAL_AXIS);
    }

    static boolean ignite(ServerPlayer player, BlockPos pos) {
        Level level = player.level();
        if (level.dimension() != Level.OVERWORLD && level.dimension() != CURSED) return false;
        for (Direction right : List.of(Direction.EAST, Direction.SOUTH)) {
            BlockPos start = pos;
            for (int i = 0; i < 21 && level.isEmptyBlock(start.below()); i++) start = start.below();
            for (int i = 0; i < 21 && level.isEmptyBlock(start.relative(right.getOpposite())); i++) start = start.relative(right.getOpposite());
            int width = 0;
            int height = 0;
            while (width <= 21 && level.isEmptyBlock(start.relative(right, width))) width++;
            while (height <= 21 && level.isEmptyBlock(start.above(height))) height++;
            if (width < 2 || width > 21 || height < 3 || height > 21 || !frame(level, start, right, width, height)) continue;
            var portal = Kots3Blocks.CURSED_PORTAL.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_AXIS, right.getAxis());
            for (int x = 0; x < width; x++) {
                for (int y = 0; y < height; y++) level.setBlock(start.relative(right, x).above(y), portal, UPDATE_CLIENTS);
            }
            return true;
        }
        return false;
    }

    private static boolean frame(Level level, BlockPos start, Direction right, int width, int height) {
        for (int x = -1; x <= width; x++) {
            for (int y = -1; y <= height; y++) {
                boolean side = x == -1 || x == width;
                boolean end = y == -1 || y == height;
                if (side && end) continue;
                var state = level.getBlockState(start.relative(right, x).above(y));
                if (side || end ? !state.is(Blocks.OBSIDIAN) : !state.isAir()) return false;
            }
        }
        return true;
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moving) {
        if (level.isClientSide) return;
        Direction right = Direction.get(Direction.AxisDirection.POSITIVE, state.getValue(BlockStateProperties.HORIZONTAL_AXIS));
        for (Direction dir : List.of(right, right.getOpposite(), Direction.UP, Direction.DOWN)) {
            var adjacent = level.getBlockState(pos.relative(dir));
            if (!adjacent.is(Blocks.OBSIDIAN) && !adjacent.is(this)) {
                level.removeBlock(pos, false);
                return;
            }
        }
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (!(entity instanceof ServerPlayer player) || player.level() != level) return;
        if (player.isOnPortalCooldown()) {
            player.setPortalCooldown();
            return;
        }
        ServerLevel target = player.server.getLevel(level.dimension() == CURSED ? Level.OVERWORLD : CURSED);
        if (target == null) return;
        var data = player.getPersistentData();
        boolean returning = target.dimension() == Level.OVERWORLD && data.contains(RETURN_PORTAL);
        BlockPos anchor = returning ? BlockPos.of(data.getLong(RETURN_PORTAL)) : pos;
        Optional<BlockPos> destination = returning && safePortal(target, anchor)
                ? Optional.of(anchor) : arrival(target, anchor);
        player.setPortalCooldown();
        if (destination.isEmpty()) return;
        if (target.dimension() == CURSED) data.putLong(RETURN_PORTAL, pos.asLong());
        teleport(player, target, destination.get());
    }

    public static void recoverBelowWorld(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.level().dimension() != CURSED
                || player.getY() >= player.level().getMinBuildHeight() || !player.getPersistentData().contains(RETURN_PORTAL)) return;
        var level = player.serverLevel();
        var portal = Kots3Blocks.CURSED_PORTAL.get();
        portal.arrival(level, player.blockPosition()).ifPresent(pos -> {
            player.setPortalCooldown();
            teleport(player, level, pos);
        });
    }

    private static void teleport(ServerPlayer player, ServerLevel target, BlockPos destination) {
        player.setDeltaMovement(Vec3.ZERO);
        player.resetFallDistance();
        player.teleportTo(target, destination.getX() + 0.5, destination.getY(), destination.getZ() + 0.5,
                Set.of(), player.getYRot(), player.getXRot());
    }

    private boolean safePortal(ServerLevel level, BlockPos feet) {
        return level.getWorldBorder().isWithinBounds(feet) && level.getBlockState(feet).is(this)
                && level.getBlockState(feet.above()).is(this) && level.getBlockState(feet.below()).is(Blocks.OBSIDIAN);
    }

    Optional<BlockPos> arrival(ServerLevel target, BlockPos pos) {
        if (!target.getWorldBorder().isWithinBounds(pos)) return Optional.empty();
        // Level.getHeight returns minBuildHeight for unloaded chunks. Read the completed chunk directly.
        var chunk = target.getChunk(pos.getX() >> 4, pos.getZ() >> 4);
        int top = chunk.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.getX() & 15, pos.getZ() & 15);
        BlockPos surface = new BlockPos(pos.getX(), top < target.getMinBuildHeight() ? target.getSeaLevel() : top + 1, pos.getZ());
        for (BlockPos nearby : BlockPos.betweenClosed(surface.offset(-4, -6, -4), surface.offset(4, 6, 4))) {
            if (safePortal(target, nearby)) return Optional.of(nearby.immutable());
        }
        for (int offset = 1; offset <= 16; offset++) {
            BlockPos start = surface.above(offset);
            if (start.getY() + 3 >= target.getMaxBuildHeight()) break;
            boolean clear = true;
            for (BlockPos point : BlockPos.betweenClosed(start.offset(-1, -1, -1), start.offset(2, 3, 1))) {
                if (!target.getWorldBorder().isWithinBounds(point) || !target.isEmptyBlock(point)) {
                    clear = false;
                    break;
                }
            }
            if (!clear) continue;
            for (int x = -1; x <= 2; x++) {
                for (int z = -1; z <= 1; z++) target.setBlockAndUpdate(start.offset(x, -1, z), Blocks.OBSIDIAN.defaultBlockState());
                for (int y = 0; y <= 3; y++) {
                    if (x == -1 || x == 2 || y == 3) target.setBlockAndUpdate(start.offset(x, y, 0), Blocks.OBSIDIAN.defaultBlockState());
                }
            }
            for (int x = 0; x < 2; x++) {
                for (int y = 0; y < 3; y++) target.setBlock(start.offset(x, y, 0), defaultBlockState(), UPDATE_CLIENTS);
            }
            if (safePortal(target, start)) return Optional.of(start);
        }
        return Optional.empty();
    }
}
