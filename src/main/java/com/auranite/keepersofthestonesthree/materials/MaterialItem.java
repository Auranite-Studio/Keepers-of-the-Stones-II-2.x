package com.auranite.keepersofthestonesthree.materials;

import com.auranite.keepersofthestonesthree.elements.wind.server.WindStoneAbilityHandler;
import com.auranite.keepersofthestonesthree.equipment.item.ElementalStoneItem;
import com.auranite.keepersofthestonesthree.registry.Kots3Items;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import top.theillusivec4.curios.api.CuriosApi;

import java.util.List;

public class MaterialItem extends Item {
    public MaterialItem(Properties properties) {
        super(properties);
    }

    public static Item item(String id) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("kots", id));
    }

    static String element(ItemStack stack) {
        if (!(stack.getItem() instanceof ElementalStoneItem)) return "";
        for (String id : Kots3Items.ELEMENTS) if (stack.is(item(id + "_stone"))) return id;
        return "";
    }

    static String equipped(Player player) {
        return CuriosApi.getCuriosInventory(player).flatMap(handler -> handler.getStacksHandler("stone"))
                .map(handler -> element(handler.getStacks().getStackInSlot(0))).orElse("");
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        if (this != item("amplifier_ring")) return;
        List<AmplifierRingStats.Roll> rolls = AmplifierRingStats.read(stack);
        if (rolls.isEmpty()) {
            tooltip.add(Component.translatable("tooltip.kots.amplifier_ring.hidden").withStyle(ChatFormatting.DARK_GRAY));
            return;
        }
        for (AmplifierRingStats.Roll roll : rolls) {
            tooltip.add(roll.describe());
        }
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (this != item("cursed_world")) return InteractionResult.PASS;
        if (context.getLevel().isClientSide) return InteractionResult.SUCCESS;
        if (!(context.getPlayer() instanceof ServerPlayer player) || !PortalPoint.ignite(player,
                context.getClickedPos().relative(context.getClickedFace()))) return InteractionResult.FAIL;
        context.getItemInHand().hurtAndBreak(1, player, context.getHand() == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
        return InteractionResult.CONSUME;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (this == item("cursed_world")) return InteractionResultHolder.pass(held);
        if (this == item("amplifier_ring")) {
            var stone = player.getMainHandItem();
            if (hand != InteractionHand.OFF_HAND || element(stone).isEmpty()) return InteractionResultHolder.pass(held);
            if (player instanceof ServerPlayer server) {
                player.getCooldowns().removeCooldown(stone.getItem());
                if (stone.is(Kots3Items.AIR_STONE.get())) WindStoneAbilityHandler.resetGustCooldown(server);
                held.hurtAndBreak(1, player, EquipmentSlot.OFFHAND);
            }
        } else if (player instanceof ServerPlayer server) {
            boolean empty = this == item("empty_characteristics_card");
            ItemStack card = empty ? new ItemStack(item("characteristics_card")) : held;
            CompoundTag tag = card.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
            if (empty || !tag.hasUUID("Owner") || player.getUUID().equals(tag.getUUID("Owner"))) {
                tag.putUUID("Owner", player.getUUID());
                tag.putString("Name", player.getName().getString());
                tag.putInt("Level", player.experienceLevel);
                tag.putInt("Experience", player.totalExperience);
                tag.putFloat("Health", player.getMaxHealth());
                tag.putInt("Armor", player.getArmorValue());
                tag.putDouble("Attack", player.getAttributeValue(Attributes.ATTACK_DAMAGE));
                card.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
            }
            server.sendSystemMessage(Component.translatable("message.kots.card", tag.getString("Name"), tag.getInt("Level"),
                    tag.getInt("Experience"), tag.getFloat("Health"), tag.getInt("Armor"), tag.getDouble("Attack")));
            if (empty) held = ItemUtils.createFilledResult(held, player, card);
        }
        return InteractionResultHolder.sidedSuccess(held, level.isClientSide);
    }
}
