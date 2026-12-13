package com.auranite.keepersofthestonesthree.materials;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BushBlock;

public final class WildPlant extends BushBlock {
    @Override
    protected com.mojang.serialization.MapCodec<WildPlant> codec() {
        return com.mojang.serialization.MapCodec.unit(this);
    }

    public WildPlant() {
        super(Properties.ofFullCopy(Blocks.POPPY));
    }
}
