package com.auranite.keepersofthestonesthree.materials;

import com.auranite.keepersofthestonesthree.registry.Kots3Blocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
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
import net.minecraft.world.level.saveddata.SavedData;

import java.util.List;

public final class PortalPoint extends Block {
    static final ResourceKey<Level> CURSED = ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse("kots:cursed_world"));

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
        if (this != Kots3Blocks.CURSED_PORTAL.get() || level.isClientSide) return;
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
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        if (this != Kots3Blocks.CURSED_PORTAL.get() && level instanceof ServerLevel server) {
            Pair pair = Pair.get(server);
            pair.positions.putLong(this == Kots3Blocks.BLUE.get() ? "Blue" : "Orange", pos.asLong());
            pair.setDirty();
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (this != Kots3Blocks.CURSED_PORTAL.get() && level instanceof ServerLevel server && !next.is(this)) {
            Pair pair = Pair.get(server);
            String key = this == Kots3Blocks.BLUE.get() ? "Blue" : "Orange";
            if (pair.positions.getLong(key) == pos.asLong()) pair.positions.remove(key);
            pair.setDirty();
        }
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (!(entity instanceof ServerPlayer player)) return;
        if (player.isOnPortalCooldown()) {
            player.setPortalCooldown();
            return;
        }
        ServerLevel target = player.serverLevel();
        BlockPos destination;
        if (this == Kots3Blocks.CURSED_PORTAL.get()) {
            target = player.server.getLevel(level.dimension() == CURSED ? Level.OVERWORLD : CURSED);
            if (target == null) return;
            var data = player.getPersistentData();
            if (target.dimension() == Level.OVERWORLD && data.contains("Kots3ReturnPortal")) {
                destination = BlockPos.of(data.getLong("Kots3ReturnPortal"));
                if (!target.getBlockState(destination).is(this)) destination = target.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, destination);
            } else {
                if (target.dimension() == CURSED) data.putLong("Kots3ReturnPortal", pos.asLong());
                destination = arrival(target, pos);
            }
        } else {
            var positions = Pair.get(target).positions;
            String key = this == Kots3Blocks.BLUE.get() ? "Orange" : "Blue";
            if (!positions.contains(key)) return;
            destination = BlockPos.of(positions.getLong(key));
        }
        player.setPortalCooldown();
        player.teleportTo(target, destination.getX() + 0.5, destination.getY(), destination.getZ() + 0.5, player.getYRot(), player.getXRot());
    }

    private BlockPos arrival(ServerLevel target, BlockPos pos) {
        BlockPos surface = target.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos);
        for (BlockPos nearby : BlockPos.betweenClosed(surface.offset(-4, -6, -4), surface.offset(4, 6, 4))) {
            if (target.getBlockState(nearby).is(this)) return nearby.immutable();
        }
        for (int offset = 1; offset <= 16; offset++) {
            BlockPos start = surface.above(offset);
            if (start.getY() + 3 >= target.getMaxBuildHeight()) break;
            boolean clear = true;
            for (BlockPos point : BlockPos.betweenClosed(start.offset(-1, -1, -1), start.offset(2, 3, 1))) {
                if (!target.isEmptyBlock(point)) {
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
            return start;
        }
        return surface;
    }

    private static final class Pair extends SavedData {
        final CompoundTag positions;

        Pair(CompoundTag positions) {
            this.positions = positions;
        }

        static Pair get(ServerLevel level) {
            return level.getServer().overworld().getDataStorage().computeIfAbsent(new Factory<>(
                    () -> new Pair(new CompoundTag()), (tag, registries) -> new Pair(tag)), "kots_portal_pair");
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            return positions.copy();
        }
    }
}
