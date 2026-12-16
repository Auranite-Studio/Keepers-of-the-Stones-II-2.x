package com.auranite.keepersofthestonesthree.materials;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

import java.util.List;

/**
 * Ring that replaces Curios' raw attribute list with the translated characteristic lines
 * shown by {@link MaterialItem#appendHoverText}.
 */
public final class AmplifierRingItem extends MaterialItem implements ICurioItem {
    public AmplifierRingItem(Properties properties) {
        super(properties);
    }

    @Override
    public List<Component> getAttributesTooltip(List<Component> tooltip, Item.TooltipContext context,
                                                ItemStack stack) {
        return List.of();
    }
}
