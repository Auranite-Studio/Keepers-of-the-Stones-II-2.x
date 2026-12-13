package com.auranite.keepersofthestonesthree.materials;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.VaultBlock;
import net.minecraft.world.level.block.entity.vault.VaultBlockEntity;
import net.minecraft.world.level.block.entity.vault.VaultConfig;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Optional;
import java.util.UUID;

public final class MaterialVault extends VaultBlock {
    private final String material;

    public MaterialVault(String material) {
        super(Properties.ofFullCopy(Blocks.VAULT).noLootTable());
        this.material = material;
    }

    private VaultConfig config() {
        var loot = ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.fromNamespaceAndPath("kots", "vaults/" + material));
        return new VaultConfig(loot, 4, 4.5, new ItemStack(MaterialItem.item(material + "_key")), Optional.empty());
    }

    @Override
    public VaultBlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        VaultBlockEntity entity = new VaultBlockEntity(pos, state);
        entity.setConfig(config());
        return entity;
    }

    // Old saves used kots:device for both vaults. The next save writes minecraft:vault.
    public VaultBlockEntity legacyEntity(BlockPos pos, BlockState state) {
        return new VaultBlockEntity(pos, state) {
            @Override
            protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
                setConfig(config());
                if (tag.contains("Recipients")) {
                    ListTag players = new ListTag();
                    for (String id : tag.getCompound("Recipients").getAllKeys()) {
                        players.add(NbtUtils.createUUID(UUID.fromString(id)));
                    }
                    CompoundTag serverData = new CompoundTag();
                    serverData.put("rewarded_players", players);
                    tag.put("server_data", serverData);
                }
                super.loadAdditional(tag, registries);
            }
        };
    }
}
