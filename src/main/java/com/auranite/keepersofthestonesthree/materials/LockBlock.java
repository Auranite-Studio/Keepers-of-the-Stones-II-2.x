package com.auranite.keepersofthestonesthree.materials;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;

public final class LockBlock extends Block {
    private final int radius;

    public LockBlock(int radius, float resistance) {
        super(Properties.of().strength(5, resistance).requiresCorrectToolForDrops());
        this.radius = radius;
        registerDefaultState(defaultBlockState().setValue(BlockStateProperties.POWERED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.POWERED);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        if (!level.isClientSide && !old.is(this)) update(state, level, pos);
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moving) {
        if (radius == 24 && !level.isClientSide) update(state, level, pos);
    }

    private void update(BlockState state, Level level, BlockPos pos) {
        boolean powered = radius == 24 && level.hasNeighborSignal(pos);
        if (powered != state.getValue(BlockStateProperties.POWERED)) level.setBlockAndUpdate(pos, state.setValue(BlockStateProperties.POWERED, powered));
        if (radius == 8 || powered) level.scheduleTick(pos, this, 1);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (radius == 24 && !state.getValue(BlockStateProperties.POWERED)) return;
        AABB area = new AABB(pos).inflate(radius);
        if (level.players().stream().anyMatch(player -> area.contains(player.position()))) {
            for (var entity : level.getEntitiesOfClass(LivingEntity.class, area)) PowerLock.apply(entity, 200);
        }
        level.scheduleTick(pos, this, 10);
    }
}
