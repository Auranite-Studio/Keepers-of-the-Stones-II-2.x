package com.auranite.keepersofthestonesthree.equipment;

import com.auranite.keepersofthestonesthree.registry.Kots3Items;
import com.auranite.keepersofthestonesthree.registry.Kots3Sounds;
import com.auranite.keepersofthestonesthree.network.PlayerAnimationPayload;
import com.auranite.keepersofthestonesthree.network.StoneGlowPayload;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.item.ItemTossEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;

/** Reconciles all stone sets in two passes, so changing elements never saves elemental armor. */
public class ElementalStoneCuriosHandler {
    public static final TagKey<Item> BOUND_WEAPONS = TagKey.create(Registries.ITEM,
            ResourceLocation.fromNamespaceAndPath("kots", "bound_weapons"));
    private static final EquipmentSlot[] ARMOR_SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final String[] SLOT_NAMES = {"Head", "Chest", "Legs", "Feet"};
    private static final String GLOW_ACTIVE_TAG = "Kots3StoneGlowActive";
    private static final int GLOW_DURATION_TICKS = 40;
    private static final Map<UUID, Integer> SENT_GLOW_COLORS = new HashMap<>();
    private static final Map<UUID, TimedGlow> ACTIVE_GLOWS = new HashMap<>();

    private record TimedGlow(int color, int ticksLeft) {}

    private enum StoneSet {
        FIRE("Kots3FireSetGranted", "Kots3OriginalArmor", Kots3Items.FIRE_STONE, Kots3Items.FIRE_SWORD,
                Kots3Items.FIRE_ARMOR_HELMET, Kots3Items.FIRE_ARMOR_CHESTPLATE,
                Kots3Items.FIRE_ARMOR_LEGGINGS, Kots3Items.FIRE_ARMOR_BOOTS, 0xFF5500),
        WIND("Kots3WindSetGranted", "Kots3WindOriginalArmor", Kots3Items.AIR_STONE, Kots3Items.AIR_RAPIER,
                Kots3Items.AIR_ARMOR_HELMET, Kots3Items.AIR_ARMOR_CHESTPLATE,
                Kots3Items.AIR_ARMOR_LEGGINGS, Kots3Items.AIR_ARMOR_BOOTS, 0x00FFFF),
        EARTH("Kots3EarthSetGranted", "Kots3EarthOriginalArmor", Kots3Items.EARTH_STONE, Kots3Items.EARTH_HAMMER,
                Kots3Items.EARTH_ARMOR_HELMET, Kots3Items.EARTH_ARMOR_CHESTPLATE,
                Kots3Items.EARTH_ARMOR_LEGGINGS, Kots3Items.EARTH_ARMOR_BOOTS, 0x8B4513),
        WATER("Kots3WaterSetGranted", "Kots3WaterOriginalArmor", Kots3Items.WATER_STONE, Kots3Items.WATER_KATANA,
                Kots3Items.WATER_ARMOR_HELMET, Kots3Items.WATER_ARMOR_CHESTPLATE,
                Kots3Items.WATER_ARMOR_LEGGINGS, Kots3Items.WATER_ARMOR_BOOTS, 0x0080FF),
        ETHER("Kots3EtherSetGranted", "Kots3EtherOriginalArmor", Kots3Items.ETHER_STONE, Kots3Items.ETHER_GLAIVE,
                Kots3Items.ETHER_ARMOR_HELMET, Kots3Items.ETHER_ARMOR_CHESTPLATE,
                Kots3Items.ETHER_ARMOR_LEGGINGS, Kots3Items.ETHER_ARMOR_BOOTS, 0x24B3A7),
        ICE("Kots3IceSetGranted", "Kots3IceOriginalArmor", Kots3Items.ICE_STONE, Kots3Items.ICE_SPEAR,
                Kots3Items.ICE_ARMOR_HELMET, Kots3Items.ICE_ARMOR_CHESTPLATE,
                Kots3Items.ICE_ARMOR_LEGGINGS, Kots3Items.ICE_ARMOR_BOOTS, 0x00BFFF),
        LIGHTNING("Kots3LightningSetGranted", "Kots3LightningOriginalArmor", Kots3Items.LIGHTNING_STONE, Kots3Items.LIGHTNING_FALCHION,
                Kots3Items.LIGHTNING_ARMOR_HELMET, Kots3Items.LIGHTNING_ARMOR_CHESTPLATE,
                Kots3Items.LIGHTNING_ARMOR_LEGGINGS, Kots3Items.LIGHTNING_ARMOR_BOOTS, 0xD86DF5);

        final String grantedTag;
        final String armorTag;
        final Supplier<Item> stone;
        final Supplier<Item> weapon;
        final List<Supplier<Item>> armor;
        final int glowColor;

        StoneSet(String grantedTag, String armorTag, Supplier<Item> stone, Supplier<Item> weapon,
                 Supplier<Item> helmet, Supplier<Item> chestplate, Supplier<Item> leggings, Supplier<Item> boots,
                 int glowColor) {
            this.grantedTag = grantedTag;
            this.armorTag = armorTag;
            this.stone = stone;
            this.weapon = weapon;
            this.armor = List.of(helmet, chestplate, leggings, boots);
            this.glowColor = glowColor;
        }

        boolean isArmor(ItemStack stack) {
            return !stack.isEmpty() && armor.stream().anyMatch(item -> stack.is(item.get()));
        }
    }

    public static boolean hasFireSetGranted(ServerPlayer player) {
        return player.getPersistentData().getBoolean(StoneSet.FIRE.grantedTag);
    }

    public static boolean hasWindSetGranted(ServerPlayer player) {
        return player.getPersistentData().getBoolean(StoneSet.WIND.grantedTag);
    }

    public static boolean hasEarthSetGranted(ServerPlayer player) {
        return player.getPersistentData().getBoolean(StoneSet.EARTH.grantedTag);
    }

    public static boolean hasWaterSetGranted(ServerPlayer player) {
        return player.getPersistentData().getBoolean(StoneSet.WATER.grantedTag);
    }

    public static boolean hasEtherSetGranted(ServerPlayer player) {
        return player.getPersistentData().getBoolean(StoneSet.ETHER.grantedTag);
    }

    public static boolean hasIceSetGranted(ServerPlayer player) {
        return player.getPersistentData().getBoolean(StoneSet.ICE.grantedTag);
    }

    public static boolean hasLightningSetGranted(ServerPlayer player) {
        return player.getPersistentData().getBoolean(StoneSet.LIGHTNING.grantedTag);
    }

    public static boolean hasFireStoneEquipped(ServerPlayer player) {
        return hasStoneEquipped(player, StoneSet.FIRE);
    }

    public static boolean hasWindStoneEquipped(ServerPlayer player) {
        return hasStoneEquipped(player, StoneSet.WIND);
    }

    public static boolean hasEarthStoneEquipped(ServerPlayer player) {
        return hasStoneEquipped(player, StoneSet.EARTH);
    }

    public static boolean hasWaterStoneEquipped(ServerPlayer player) {
        return hasStoneEquipped(player, StoneSet.WATER);
    }

    public static boolean hasEtherStoneEquipped(ServerPlayer player) {
        return hasStoneEquipped(player, StoneSet.ETHER);
    }

    public static boolean hasIceStoneEquipped(ServerPlayer player) {
        return hasStoneEquipped(player, StoneSet.ICE);
    }

    public static boolean hasLightningStoneEquipped(ServerPlayer player) {
        return hasStoneEquipped(player, StoneSet.LIGHTNING);
    }

    public static boolean hasAnyActiveStone(ServerPlayer player) {
        for (StoneSet set : StoneSet.values()) {
            if (hasStoneEquipped(player, set)) return true;
        }
        return false;
    }

    private static boolean hasStoneEquipped(ServerPlayer player, StoneSet set) {
        return CuriosApi.getCuriosInventory(player).flatMap(handler -> handler.getStacksHandler("stone"))
                .map(handler -> {
                    var stacks = handler.getStacks();
                    for (int slot = 0; slot < stacks.getSlots(); slot++) {
                        if (stacks.getStackInSlot(slot).is(set.stone.get())) return true;
                    }
                    return false;
                }).orElse(false);
    }

    public static boolean isBoundWeapon(ItemStack stack) {
        return stack.is(BOUND_WEAPONS);
    }

    /** Right-click equips a held stone only when the single Curios stone slot is empty. */
    public static InteractionResultHolder<ItemStack> useHeldStone(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!hasEmptyStoneSlot(player, stack)) return InteractionResultHolder.pass(stack);
        if (!level.isClientSide) equipHeldStone(player, hand);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    private static boolean hasEmptyStoneSlot(Player player, ItemStack stack) {
        return CuriosApi.getCuriosInventory(player)
                .flatMap(handler -> handler.getStacksHandler("stone"))
                .map(stacksHandler -> {
                    var stacks = stacksHandler.getStacks();
                    return stacks.getSlots() > 0 && stacks.getStackInSlot(0).isEmpty()
                            && CuriosApi.isStackValid(new SlotContext("stone", player, 0, false, true), stack);
                }).orElse(false);
    }

    private static void equipHeldStone(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.isEmpty()) return;
        CuriosApi.getCuriosInventory(player).ifPresent(inventory ->
                inventory.getStacksHandler("stone").ifPresent(stacksHandler -> {
                    var stacks = stacksHandler.getStacks();
                    if (stacks.getSlots() <= 0 || !stacks.getStackInSlot(0).isEmpty()) return;
                    SlotContext slot = new SlotContext("stone", player, 0, false, true);
                    if (!CuriosApi.isStackValid(slot, stack)) return;
                    inventory.setEquippedCurio("stone", 0, stack.copyWithCount(1));
                    stack.shrink(1);
                    if (stack.isEmpty()) player.setItemInHand(hand, ItemStack.EMPTY);
                }));
    }

    @SubscribeEvent
    public void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if ((event.getTarget() instanceof ItemFrame || event.getTarget() instanceof ArmorStand)
                && (isBoundWeapon(event.getEntity().getMainHandItem())
                // Better Combat masks two-handed weapons in getOffhandItem(); inspect the stored stack.
                || isBoundWeapon(event.getEntity().getInventory().offhand.get(0)))) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onItemToss(ItemTossEvent event) {
        if (!event.getEntity().level().isClientSide && isBoundWeapon(event.getEntity().getItem())) {
            ItemStack stack = event.getEntity().getItem();
            event.setCanceled(true);
            event.getEntity().discard();
            if (event.getPlayer() instanceof ServerPlayer player) {
                player.getInventory().add(stack);
            }
        }
    }

    @SubscribeEvent
    public void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !player.isAlive()) return;

        // Always restore an outgoing set before saving the armor for an incoming set.
        boolean removed = false;
        boolean equipped = false;
        StoneSet activeSet = null;
        for (StoneSet set : StoneSet.values()) {
            if (hasSetState(player, set) && !hasStoneEquipped(player, set)) {
                removeSet(player, set);
                removed = true;
            }
        }
        for (StoneSet set : StoneSet.values()) {
            if (hasStoneEquipped(player, set)) {
                equipped |= !player.getPersistentData().getBoolean(set.grantedTag);
                grantSet(player, set);
                activeSet = set;
            }
        }
        if (equipped) {
            startStoneGlow(player, activeSet.glowColor);
        } else if (removed) {
            clearStoneGlow(player);
        } else {
            tickStoneGlow(player);
        }
        if (equipped || removed) {
            SoundEvent sound = equipped ? Kots3Sounds.STONE_ACTIVATION.get()
                    : Kots3Sounds.STONE_DEACTIVATION.get();
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                    sound, SoundSource.PLAYERS, 1.0F, 1.0F);
            PlayerAnimationPayload.play(player, equipped ? "kots:animation.player.transformation"
                    : "kots:animation.player.detransformation", true, false);
        }
    }

    @SubscribeEvent
    public void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        clearStoneGlow(player);
        player.getPersistentData().remove("Kots3TemporaryPowers");
        for (StoneSet set : StoneSet.values()) {
            if (!hasStoneEquipped(player, set)) removeSet(player, set);
        }
        for (StoneSet set : StoneSet.values()) {
            if (!hasStoneEquipped(player, set)) continue;
            CompoundTag data = player.getPersistentData();
            if (data.getBoolean(set.grantedTag) && !data.contains(set.armorTag) && hasArmorEquipped(player, set)) {
                removeArmor(player, set);
                data.remove(set.grantedTag);
            }
            grantSet(player, set);
        }
        syncStoneGlowSnapshot(player);
    }

    @SubscribeEvent
    public void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        clearStoneGlow(player);
    }

    @SubscribeEvent
    public void onPlayerDeath(LivingDropsEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        clearStoneGlow(player);
        if (player.level().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY)) return;

        CompoundTag data = player.getPersistentData();
        Collection<ItemEntity> drops = event.getDrops();
        for (StoneSet set : StoneSet.values()) {
            drops.removeIf(item -> set.isArmor(item.getItem()) || item.getItem().is(set.weapon.get()));
            dropStone(player, set, drops);
            CompoundTag armor = data.getCompound(set.armorTag);
            for (String slotName : SLOT_NAMES) {
                if (!armor.contains(slotName)) continue;
                ItemStack original = ItemStack.parse(player.level().registryAccess(), armor.getCompound(slotName))
                        .orElse(ItemStack.EMPTY);
                if (!original.isEmpty()) {
                    drops.add(new ItemEntity(player.level(), player.getX(), player.getY() + 0.5,
                            player.getZ(), original));
                }
            }
            removeArmor(player, set);
            removeWeapon(player, set);
            // Saved armor is consumed here, even if vanilla already emptied the inventory.
            data.remove(set.armorTag);
            data.remove(set.grantedTag);
        }
    }

    private static void dropStone(ServerPlayer player, StoneSet set, Collection<ItemEntity> drops) {
        CuriosApi.getCuriosInventory(player).flatMap(handler -> handler.getStacksHandler("stone"))
                .ifPresent(handler -> {
                    var stacks = handler.getStacks();
                    for (int slot = 0; slot < stacks.getSlots(); slot++) {
                        ItemStack stack = stacks.getStackInSlot(slot);
                        if (stack.is(set.stone.get())) {
                            drops.add(new ItemEntity(player.level(), player.getX(), player.getY(),
                                    player.getZ(), stack.copy()));
                            stacks.setStackInSlot(slot, ItemStack.EMPTY);
                        }
                    }
                });
    }

    @SubscribeEvent
    public void onPlayerClone(PlayerEvent.Clone event) {
        if (!(event.getOriginal() instanceof ServerPlayer original)
                || !(event.getEntity() instanceof ServerPlayer clone)) return;
        boolean preserve = !event.isWasDeath()
                || original.level().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY);
        clearStoneGlow(original);
        clone.getPersistentData().remove(GLOW_ACTIVE_TAG);
        clone.setGlowingTag(false);
        for (StoneSet set : StoneSet.values()) {
            clone.getPersistentData().remove(set.grantedTag);
            clone.getPersistentData().remove(set.armorTag);
            if (!preserve) continue;
            CompoundTag oldData = original.getPersistentData();
            if (oldData.contains(set.grantedTag)) {
                clone.getPersistentData().putBoolean(set.grantedTag, oldData.getBoolean(set.grantedTag));
            }
            if (oldData.contains(set.armorTag)) {
                clone.getPersistentData().put(set.armorTag, oldData.getCompound(set.armorTag).copy());
            }
        }
    }

    private static void startStoneGlow(ServerPlayer player, int color) {
        CompoundTag data = player.getPersistentData();
        if (!player.hasGlowingTag()) player.setGlowingTag(true);
        if (!data.getBoolean(GLOW_ACTIVE_TAG)) data.putBoolean(GLOW_ACTIVE_TAG, true);
        ACTIVE_GLOWS.put(player.getUUID(), new TimedGlow(color, GLOW_DURATION_TICKS));

        Integer previous = SENT_GLOW_COLORS.put(player.getUUID(), color);
        if (previous == null || previous != color) broadcastStoneGlow(player, color);
    }

    private static void tickStoneGlow(ServerPlayer player) {
        TimedGlow glow = ACTIVE_GLOWS.get(player.getUUID());
        if (glow == null) {
            if (player.getPersistentData().getBoolean(GLOW_ACTIVE_TAG)) clearStoneGlow(player);
            return;
        }
        int remaining = glow.ticksLeft() - 1;
        if (remaining <= 0) {
            clearStoneGlow(player);
        } else {
            ACTIVE_GLOWS.put(player.getUUID(), new TimedGlow(glow.color(), remaining));
        }
    }

    private static void clearStoneGlow(ServerPlayer player) {
        ACTIVE_GLOWS.remove(player.getUUID());
        CompoundTag data = player.getPersistentData();
        boolean wasActive = data.getBoolean(GLOW_ACTIVE_TAG);
        if (wasActive) {
            player.setGlowingTag(false);
            data.remove(GLOW_ACTIVE_TAG);
        }
        Integer previous = SENT_GLOW_COLORS.remove(player.getUUID());
        if (wasActive || previous != null) broadcastStoneGlow(player, -1);
    }

    private static void broadcastStoneGlow(ServerPlayer player, int color) {
        PacketDistributor.sendToAllPlayers(new StoneGlowPayload(player.getUUID(), color));
    }

    private static void syncStoneGlowSnapshot(ServerPlayer joining) {
        MinecraftServer server = joining.getServer();
        if (server == null) return;
        for (ServerPlayer other : server.getPlayerList().getPlayers()) {
            if (other == joining) continue;
            TimedGlow glow = ACTIVE_GLOWS.get(other.getUUID());
            if (glow != null) {
                PacketDistributor.sendToPlayer(joining, new StoneGlowPayload(other.getUUID(), glow.color()));
            }
        }
    }

    private static boolean hasSetState(ServerPlayer player, StoneSet set) {
        return player.getPersistentData().getBoolean(set.grantedTag)
                || player.getPersistentData().contains(set.armorTag);
    }

    private static void grantSet(ServerPlayer player, StoneSet set) {
        CompoundTag data = player.getPersistentData();
        if (data.getBoolean(set.grantedTag)) return;
        if (hasArmorEquipped(player, set)) {
            data.putBoolean(set.grantedTag, true);
            return;
        }
        CompoundTag armor = new CompoundTag();
        for (int slot = 0; slot < ARMOR_SLOTS.length; slot++) {
            ItemStack original = player.getItemBySlot(ARMOR_SLOTS[slot]);
            if (!original.isEmpty() && !set.isArmor(original)) {
                armor.put(SLOT_NAMES[slot], original.save(player.level().registryAccess()));
            }
        }
        data.put(set.armorTag, armor);
        data.putBoolean(set.grantedTag, true);
        for (int slot = 0; slot < ARMOR_SLOTS.length; slot++) {
            player.setItemSlot(ARMOR_SLOTS[slot], createBoundStack(player, set.armor.get(slot).get()));
        }
        if (!player.getInventory().contains(stack -> stack.is(set.weapon.get()))) {
            player.getInventory().add(createBoundStack(player, set.weapon.get()));
        }
    }

    private static ItemStack createBoundStack(ServerPlayer player, Item item) {
        ItemStack stack = new ItemStack(item);
        stack.enchant(player.level().holderOrThrow(Enchantments.BINDING_CURSE), 1);
        stack.enchant(player.level().holderOrThrow(Enchantments.VANISHING_CURSE), 1);
        return stack;
    }

    private static void removeSet(ServerPlayer player, StoneSet set) {
        removeArmor(player, set);
        CompoundTag data = player.getPersistentData();
        if (data.contains(set.armorTag)) {
            CompoundTag armor = data.getCompound(set.armorTag);
            for (int slot = 0; slot < ARMOR_SLOTS.length; slot++) {
                ItemStack restored = armor.contains(SLOT_NAMES[slot])
                        ? ItemStack.parse(player.level().registryAccess(), armor.getCompound(SLOT_NAMES[slot]))
                                .orElse(ItemStack.EMPTY) : ItemStack.EMPTY;
                player.setItemSlot(ARMOR_SLOTS[slot], restored);
            }
        }
        data.remove(set.armorTag);
        data.remove(set.grantedTag);
        removeWeapon(player, set);
    }

    private static void removeArmor(ServerPlayer player, StoneSet set) {
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            if (set.isArmor(player.getItemBySlot(slot))) player.setItemSlot(slot, ItemStack.EMPTY);
        }
    }

    private static boolean hasArmorEquipped(Player player, StoneSet set) {
        for (ItemStack stack : player.getArmorSlots()) {
            if (set.isArmor(stack)) return true;
        }
        return false;
    }

    private static void removeWeapon(ServerPlayer player, StoneSet set) {
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            if (player.getInventory().getItem(slot).is(set.weapon.get())) {
                player.getInventory().setItem(slot, ItemStack.EMPTY);
            }
        }
    }
}
