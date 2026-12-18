package com.auranite.keepersofthestonesthree;

import com.auranite.abloom.handler.ElementDamageHandler;
import com.auranite.abloom.init.AbloomModAttributes;
import com.auranite.abloom.init.AbloomModEffects;
import com.auranite.abloom.registries.ElementalWeaponRegistry;
import com.auranite.abloom.util.ElementType;
import com.auranite.keepersofthestonesthree.equipment.ElementalStoneCuriosHandler;
import com.auranite.keepersofthestonesthree.elements.ether.server.EtherStoneAbilityHandler;
import com.auranite.keepersofthestonesthree.registry.Kots3Items;
import com.auranite.keepersofthestonesthree.materials.PowerLock;
import com.auranite.keepersofthestonesthree.elements.ether.network.SyncEtherEnergyPayload;
import com.mojang.authlib.GameProfile;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.PacketSendListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.entity.item.ItemTossEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

@GameTestHolder("kots")
@PrefixGameTestTemplate(false)
public class EtherStoneGameTests {
    private static final EtherStoneAbilityHandler HANDLER = new EtherStoneAbilityHandler();
    private static final ElementalStoneCuriosHandler EQUIPMENT = new ElementalStoneCuriosHandler();

    private static ServerPlayer createPlayer(GameTestHelper helper) {
        return createPlayer(helper, helper.getLevel());
    }

    private static ServerPlayer createPlayer(GameTestHelper helper, ServerLevel level) {
        ServerPlayer player = FakePlayerFactory.get(level, new GameProfile(UUID.randomUUID(), "Kots-Ether-Test"));
        player.setPos(helper.absoluteVec(new Vec3(1.5, 1.5, 1.5)));
        player.setNoGravity(true);
        WindStoneGameTests.setStone(player, Kots3Items.ETHER_STONE.get());
        player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Kots3Items.ETHER_GLAIVE.get()));
        player.getAttribute(AbloomModAttributes.CRIT_CHANCE).setBaseValue(-1);
        player.getAttribute(AbloomModAttributes.RESONANCE_CRIT_CHANCE).setBaseValue(0);
        HANDLER.onPlayerTick(new PlayerTickEvent.Post(player));
        return player;
    }

    private static void removePlayer(ServerPlayer player) {
        HANDLER.onPlayerLogout(new PlayerEvent.PlayerLoggedOutEvent(player));
        player.discard();
    }

    private static Villager createTarget(GameTestHelper helper) {
        Villager target = helper.spawn(EntityType.VILLAGER, new BlockPos(1, 1, 5));
        target.setNoAi(true);
        target.setNoGravity(true);
        target.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
        target.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
        target.setHealth(1000);
        return target;
    }

    private static int energy(ServerPlayer player) {
        return player.getPersistentData().getCompound("Kots3EtherState").getInt("EtherEnergy");
    }

    private static boolean armed(ServerPlayer player) {
        return player.getPersistentData().getCompound("Kots3EtherState").getBoolean("StrikeArmed");
    }

    private static void prepareStrike(GameTestHelper helper, ServerPlayer player) {
        helper.assertTrue(Kots3Items.ETHER_GLAIVE.get().use(player.level(), player, InteractionHand.MAIN_HAND)
                .getResult().consumesAction(), "right click prepares Ether Strike");
        player.releaseUsingItem();
        helper.assertTrue(armed(player), "Ether Strike remains prepared after release");
    }

    private static void restoreEnergy(ServerPlayer player, int energy) {
        HANDLER.onPlayerLogout(new PlayerEvent.PlayerLoggedOutEvent(player));
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("StoneActive", true);
        tag.putInt("EtherEnergy", energy);
        player.getPersistentData().put("Kots3EtherState", tag);
        HANDLER.onPlayerLogin(new PlayerEvent.PlayerLoggedInEvent(player));
    }

    private static void hit(ServerPlayer player, Villager target) {
        target.invulnerableTime = 0;
        target.hurt(player.damageSources().playerAttack(player), 11);
    }

    private static void directHit(ServerPlayer player, Villager target, float accumulation) {
        target.invulnerableTime = 0;
        ElementDamageHandler.dealElementDamage(target, ElementType.ETHER, 10, accumulation, player, false);
    }

    private static void assertClose(GameTestHelper helper, double actual, double expected, String message) {
        helper.assertTrue(Math.abs(actual - expected) < 0.001, message + ": expected " + expected + ", was " + actual);
    }

    /** Runs the actual packet codec and client data update without requiring a client handshake. */
    private static final class EnergySyncObserver extends ServerGamePacketListenerImpl implements AutoCloseable {
        private final ServerGamePacketListenerImpl previous;
        final List<SyncEtherEnergyPayload> payloads = new ArrayList<>();

        EnergySyncObserver(ServerPlayer player) {
            this(player, player.connection);
        }

        private EnergySyncObserver(ServerPlayer player, ServerGamePacketListenerImpl previous) {
            super(player.server, previous.getConnection(), player, CommonListenerCookie.createInitial(player.getGameProfile(), false));
            this.previous = previous;
        }

        @Override
        public void send(Packet<?> packet) {
            if (!(packet instanceof ClientboundCustomPayloadPacket custom)
                    || !(custom.payload() instanceof SyncEtherEnergyPayload payload)) return;
            FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
            try {
                SyncEtherEnergyPayload.STREAM_CODEC.encode(buffer, payload);
                SyncEtherEnergyPayload decoded = SyncEtherEnergyPayload.STREAM_CODEC.decode(buffer);
                payloads.add(decoded);
                IPayloadContext context = (IPayloadContext) Proxy.newProxyInstance(IPayloadContext.class.getClassLoader(),
                        new Class<?>[]{IPayloadContext.class}, (proxy, method, arguments) -> switch (method.getName()) {
                            case "player" -> player;
                            case "enqueueWork" -> {
                                ((Runnable) arguments[0]).run();
                                yield CompletableFuture.completedFuture(null);
                            }
                            default -> throw new UnsupportedOperationException(method.getName());
                        });
                decoded.handle(context);
            } finally { buffer.release(); }
        }

        @Override
        public void send(Packet<?> packet, PacketSendListener listener) {
            send(packet);
        }

        @Override
        public void close() {
            player.connection = previous;
        }
    }

    @GameTest(template = "empty", batch = "ether_stone", skyAccess = true)
    public static void glaiveStagesHaveTheRequestedElementsDamageAndRP(GameTestHelper helper) {
        var stages = ElementalWeaponRegistry.getStages(ResourceLocation.parse("kots:ether_glaive"));
        helper.assertValueEqual(stages.stream().map(stage -> stage.element()).toList(),
                List.of(ElementType.PHYSICAL, ElementType.PHYSICAL, ElementType.ETHER, ElementType.ETHER), "glaive elements");
        helper.assertValueEqual(stages.stream().map(stage -> stage.accumulation()).toList(), List.of(2.0F, 3.0F, 3.0F, 7.0F), "glaive RP");
        helper.assertValueEqual(stages.stream().map(stage -> stage.damageMultiplier()).toList(), List.of(0.45F, 0.6F, 0.85F, 1.0F), "glaive multipliers");
        ServerPlayer player = createPlayer(helper);
        try {
            restoreEnergy(player, 0);
            Villager target = createTarget(helper);
            double[] damage = {4.95, 6.6, 11.6875, 13.75};
            for (int stage = 0; stage < 4; stage++) {
                float health = target.getHealth();
                hit(player, target);
                assertClose(helper, health - target.getHealth(), damage[stage], "ordinary stage " + (stage + 1));
                helper.assertValueEqual(energy(player), stage < 2 ? 0 : (stage - 1) * 10, "energy after stage " + (stage + 1));
            }
            helper.assertValueEqual(ElementDamageHandler.getElementPoints(target, ElementType.PHYSICAL), 7, "physical RP with 40% buildup");
            helper.assertValueEqual(ElementDamageHandler.getElementPoints(target, ElementType.ETHER), 14, "ether RP with 40% buildup");
            helper.assertFalse(player.getMainHandItem().isDamageableItem(), "glaive has no durability");
            helper.succeed();
        } finally { removePlayer(player); }
    }

    @GameTest(template = "empty", batch = "ether_stone", skyAccess = true)
    public static void preparedEtherStageShattersClearsEnergyAndPreservesAccumulatedRP(GameTestHelper helper) {
        ServerPlayer player = createPlayer(helper);
        try {
            Villager target = createTarget(helper);
            prepareStrike(helper, player);
            ElementDamageHandler.addElementPoints(target, ElementType.ETHER, 37);
            hit(player, target);
            hit(player, target);
            helper.assertValueEqual(energy(player), 100, "physical hits preserve starting energy");
            helper.assertTrue(armed(player), "physical hits preserve preparation");
            float health = target.getHealth();
            hit(player, target);
            assertClose(helper, health - target.getHealth(), 11 * 0.85 * 1.25 * 4.65, "third stage includes 220 glaive and 45 stone frequency");
            helper.assertValueEqual(energy(player), 0, "prepared strike clears energy without recovering from itself");
            helper.assertFalse(armed(player), "successful strike consumes preparation");
            helper.assertValueEqual(ElementDamageHandler.getElementPoints(target, ElementType.ETHER), 37, "shattered hit preserves RP exactly");
            helper.assertValueEqual(target.getEffect(AbloomModEffects.CORRUPTION).getDuration(), 120, "half duration ether resonance");
            target.removeEffect(AbloomModEffects.CORRUPTION);
            hit(player, target);
            helper.assertValueEqual(energy(player), 10, "next ether hit starts rebuilding from zero");
            helper.assertValueEqual(ElementDamageHandler.getElementPoints(target, ElementType.ETHER), 47, "stage four still adds its own RP");
            hit(player, target);
            helper.assertValueEqual(ElementDamageHandler.getElementPoints(target, ElementType.PHYSICAL), 10, "stage progression loops normally");
            helper.succeed();
        } finally { removePlayer(player); }
    }

    @GameTest(template = "empty", batch = "ether_stone", skyAccess = true)
    public static void directEtherStrikeUsesTargetResistanceAndPreservesEveryElementsRP(GameTestHelper helper) {
        ServerPlayer player = createPlayer(helper);
        try {
            Villager target = createTarget(helper);
            player.getAttribute(AbloomModAttributes.ETHER_RESIST_MOD).setBaseValue(0.6);
            target.getAttribute(AbloomModAttributes.ETHER_RESIST_MOD).setBaseValue(0.25);
            ElementDamageHandler.addElementPoints(target, ElementType.ETHER, 99);
            ElementDamageHandler.addElementPoints(target, ElementType.FIRE, 23);
            prepareStrike(helper, player);
            directHit(player, target, 100);
            assertClose(helper, 1000 - target.getHealth(), 10 * 1.25 * 0.75 * 4.65, "direct strike uses target's 25% resistance once");
            helper.assertValueEqual(energy(player), 0, "direct strike resets energy once");
            helper.assertValueEqual(ElementDamageHandler.getElementPoints(target, ElementType.ETHER), 99, "no RP reset or accumulation");
            helper.assertValueEqual(ElementDamageHandler.getElementPoints(target, ElementType.FIRE), 23, "other element RP preserved");
            target.removeEffect(AbloomModEffects.CORRUPTION);
            hit(player, target);
            helper.assertValueEqual(ElementDamageHandler.getElementPoints(target, ElementType.PHYSICAL), 3, "direct API did not advance glaive stages");
            helper.succeed();
        } finally { removePlayer(player); }
    }

    @GameTest(template = "empty", batch = "ether_stone", skyAccess = true)
    public static void powerLockReducesBothEtherStrikePathsOnce(GameTestHelper helper) {
        for (boolean direct : new boolean[]{true, false}) {
            float normal = strikeDamage(helper, direct, false);
            helper.assertTrue(normal > 0, "strike deals damage");
            assertClose(helper, strikeDamage(helper, direct, true), normal * 0.25, "locked strike, direct=" + direct);
        }
        helper.succeed();
    }

    private static float strikeDamage(GameTestHelper helper, boolean direct, boolean locked) {
        ServerPlayer player = createPlayer(helper);
        Villager target = createTarget(helper);
        try {
            prepareStrike(helper, player);
            if (!direct) {
                hit(player, target);
                hit(player, target);
            }
            if (locked) PowerLock.apply(player, 200);
            float before = target.getHealth();
            if (direct) directHit(player, target, 0);
            else hit(player, target);
            helper.assertValueEqual(energy(player), 0, "strike consumed");
            return before - target.getHealth();
        } finally {
            target.discard();
            removePlayer(player);
        }
    }

    @GameTest(template = "empty", batch = "ether_stone", skyAccess = true)
    public static void ordinaryAndShatteredResonancesRestoreEnergyAndRespectTheCap(GameTestHelper helper) {
        ServerPlayer player = createPlayer(helper);
        try {
            Villager target = createTarget(helper);
            restoreEnergy(player, 20);
            directHit(player, target, 100);
            helper.assertValueEqual(energy(player), 80, "normal threshold adds fifty plus ten");
            helper.assertValueEqual(ElementDamageHandler.getElementPoints(target, ElementType.ETHER), 0, "normal threshold still resets its RP");
            helper.assertValueEqual(target.getEffect(AbloomModEffects.CORRUPTION).getDuration(), 240, "full duration normal ether resonance");
            ElementDamageHandler.triggerShatteredResonanceExplosion(target, ElementType.ETHER, 1, 45, player);
            helper.assertValueEqual(energy(player), 120, "external shattered resonance restores fifty up to cap");
            restoreEnergy(player, 20);
            ElementDamageHandler.triggerShatteredResonanceExplosion(target, ElementType.FIRE, 1, 0, player);
            helper.assertValueEqual(energy(player), 20, "other resonance elements give no ether energy");
            helper.succeed();
        } finally { removePlayer(player); }
    }

    @GameTest(template = "empty", batch = "ether_stone", skyAccess = true)
    public static void reachingOneHundredRequiresRightClickBeforeTheFollowingStrike(GameTestHelper helper) {
        ServerPlayer player = createPlayer(helper);
        try {
            Villager target = createTarget(helper);
            restoreEnergy(player, 90);
            directHit(player, target, 3);
            helper.assertValueEqual(energy(player), 100, "ninety energy hit recovers ten");
            helper.assertFalse(target.hasEffect(AbloomModEffects.CORRUPTION), "hit starts below the strike threshold");
            helper.assertValueEqual(ElementDamageHandler.getElementPoints(target, ElementType.ETHER), 3, "ordinary hit adds RP");
            directHit(player, target, 3);
            helper.assertValueEqual(energy(player), 110, "one hundred energy alone does not trigger a strike");
            helper.assertFalse(target.hasEffect(AbloomModEffects.CORRUPTION), "ordinary hit stays ordinary without preparation");
            helper.assertValueEqual(ElementDamageHandler.getElementPoints(target, ElementType.ETHER), 6, "unprepared hit adds RP");
            prepareStrike(helper, player);
            directHit(player, target, 100);
            helper.assertValueEqual(energy(player), 0, "prepared hit clears all one hundred ten energy");
            helper.assertValueEqual(ElementDamageHandler.getElementPoints(target, ElementType.ETHER), 6, "prepared shattered hit preserves RP");
            helper.succeed();
        } finally { removePlayer(player); }
    }

    @GameTest(template = "empty", batch = "ether_stone", skyAccess = true)
    public static void rightClickTogglesPreparationOncePerPressAndOnlyWithEnoughEnergy(GameTestHelper helper) {
        ServerPlayer player = createPlayer(helper);
        try {
            Item glaive = Kots3Items.ETHER_GLAIVE.get();
            restoreEnergy(player, 120);
            helper.assertFalse(armed(player), "activation does not automatically prepare a strike");
            helper.assertTrue(glaive.use(player.level(), player, InteractionHand.MAIN_HAND).getResult().consumesAction(),
                    "right click prepares the strike");
            helper.assertTrue(player.isUsingItem(), "holding right click stays in one use action");
            helper.assertTrue(armed(player), "strike prepared");
            helper.assertValueEqual(energy(player), 120, "preparation preserves energy until a confirmed hit");
            for (int repeatedUse = 0; repeatedUse < 4; repeatedUse++) {
                glaive.use(player.level(), player, InteractionHand.MAIN_HAND);
                helper.assertTrue(armed(player), "held right click cannot cancel preparation");
            }
            player.releaseUsingItem();
            helper.assertTrue(armed(player), "release preserves preparation");
            helper.assertTrue(glaive.use(player.level(), player, InteractionHand.MAIN_HAND).getResult().consumesAction(),
                    "second press cancels preparation");
            helper.assertFalse(armed(player), "preparation cancelled");
            helper.assertValueEqual(energy(player), 120, "cancel preserves the entire reserve");
            glaive.use(player.level(), player, InteractionHand.MAIN_HAND);
            helper.assertFalse(armed(player), "holding cancel cannot prepare another strike");
            player.releaseUsingItem();
            Villager target = createTarget(helper);
            directHit(player, target, 3);
            helper.assertFalse(target.hasEffect(AbloomModEffects.CORRUPTION), "cancelled strike does not shatter");
            prepareStrike(helper, player);
            directHit(player, target, 3);
            helper.assertValueEqual(energy(player), 0, "successful strike clears all one hundred twenty energy");
            helper.assertFalse(armed(player), "successful strike clears preparation");
            helper.assertFalse(glaive.use(player.level(), player, InteractionHand.MAIN_HAND).getResult().consumesAction(),
                    "spent preparation cannot be toggled to refund energy");
            helper.assertValueEqual(energy(player), 0, "no refund after a successful strike");
            restoreEnergy(player, 99);
            helper.assertFalse(glaive.use(player.level(), player, InteractionHand.MAIN_HAND).getResult().consumesAction(),
                    "less than one hundred energy cannot prepare the strike");
            helper.assertFalse(armed(player), "insufficient energy remains unprepared");
            restoreEnergy(player, 100);
            player.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(glaive));
            helper.assertFalse(glaive.use(player.level(), player, InteractionHand.OFF_HAND).getResult().consumesAction(),
                    "offhand use cannot prepare the strike");
            WindStoneGameTests.setStone(player, Items.AIR);
            helper.assertFalse(glaive.use(player.level(), player, InteractionHand.MAIN_HAND).getResult().consumesAction(),
                    "use without an active stone cannot prepare the strike");
            helper.assertFalse(armed(player), "removal clears preparation");
            helper.succeed();
        } finally { removePlayer(player); }
    }

    @GameTest(template = "empty", batch = "ether_stone", skyAccess = true)
    public static void preparationSurvivesRelogAndEndCloningAndOnlyGlaiveHitsConsumeIt(GameTestHelper helper) {
        ServerPlayer player = createPlayer(helper);
        ServerPlayer clone = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "Kots-Ether-Clone"));
        try {
            prepareStrike(helper, player);
            HANDLER.onPlayerLogout(new PlayerEvent.PlayerLoggedOutEvent(player));
            HANDLER.onPlayerLogin(new PlayerEvent.PlayerLoggedInEvent(player));
            helper.assertTrue(armed(player), "relogin preserves preparation");
            player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.STICK));
            HANDLER.onDimensionChange(new PlayerEvent.PlayerChangedDimensionEvent(player, Level.NETHER, player.level().dimension()));
            helper.assertTrue(armed(player), "dimension and weapon changes preserve preparation");
            Villager target = createTarget(helper);
            directHit(player, target, 3);
            helper.assertTrue(armed(player), "ether hit while holding another weapon keeps preparation");
            helper.assertValueEqual(energy(player), 110, "other weapon restores energy normally");
            helper.assertFalse(target.hasEffect(AbloomModEffects.CORRUPTION), "other weapon cannot consume prepared glaive strike");
            HANDLER.onPlayerClone(new PlayerEvent.Clone(clone, player, false));
            WindStoneGameTests.setStone(clone, Kots3Items.ETHER_STONE.get());
            clone.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Kots3Items.ETHER_GLAIVE.get()));
            HANDLER.onPlayerTick(new PlayerTickEvent.Post(clone));
            helper.assertTrue(armed(clone), "End clone preserves preparation");
            directHit(clone, target, 3);
            helper.assertValueEqual(energy(clone), 0, "clone consumes its reserve");
            helper.assertFalse(armed(clone), "clone consumes its preparation");
            helper.assertTrue(armed(player), "original preparation remains independent");
            helper.assertValueEqual(energy(player), 110, "original energy remains independent");
            WindStoneGameTests.setStone(player, Items.AIR);
            HANDLER.onPlayerTick(new PlayerTickEvent.Post(player));
            helper.assertFalse(armed(player), "stone removal clears preparation");
            WindStoneGameTests.setStone(player, Kots3Items.ETHER_STONE.get());
            HANDLER.onPlayerTick(new PlayerTickEvent.Post(player));
            helper.assertFalse(armed(player), "new activation is unprepared");
            helper.assertValueEqual(energy(player), 100, "new activation restores initial energy");
            helper.succeed();
        } finally { removePlayer(player); removePlayer(clone); }
    }

    @GameTest(template = "empty", batch = "ether_stone", skyAccess = true)
    public static void clientReceivesPreparationCancellationAndZeroEnergyAfterTheStrike(GameTestHelper helper) {
        ServerPlayer player = createPlayer(helper);
        try {
            try (var observer = new EnergySyncObserver(player)) {
                HANDLER.onPlayerLogin(new PlayerEvent.PlayerLoggedInEvent(player));
                helper.assertValueEqual(observer.payloads, List.of(new SyncEtherEnergyPayload(true, 100, false)), "initial reserve sync");
                prepareStrike(helper, player);
                helper.assertValueEqual(observer.payloads.getLast(), new SyncEtherEnergyPayload(true, 100, true), "preparation sync without energy change");
                helper.assertTrue(player.getPersistentData().getBoolean(SyncEtherEnergyPayload.CLIENT_ARMED_TAG), "client sees prepared strike");
                int unchanged = observer.payloads.size();
                for (int tick = 0; tick < 20; tick++) HANDLER.onPlayerTick(new PlayerTickEvent.Post(player));
                helper.assertValueEqual(observer.payloads.size(), unchanged, "unchanged state does not resend packets");
                Kots3Items.ETHER_GLAIVE.get().use(player.level(), player, InteractionHand.MAIN_HAND);
                player.releaseUsingItem();
                helper.assertValueEqual(observer.payloads.getLast(), new SyncEtherEnergyPayload(true, 100, false), "cancel sync without energy change");
                helper.assertFalse(player.getPersistentData().getBoolean(SyncEtherEnergyPayload.CLIENT_ARMED_TAG), "client sees cancellation");
                prepareStrike(helper, player);
                Villager target = createTarget(helper);
                unchanged = observer.payloads.size();
                Consumer<LivingDamageEvent.Pre> zeroDamage = event -> { if (event.getEntity() == target) event.setNewDamage(0); };
                NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, zeroDamage);
                try { directHit(player, target, 3); }
                finally { NeoForge.EVENT_BUS.unregister(zeroDamage); }
                helper.assertValueEqual(observer.payloads.size(), unchanged, "blocked strike does not send a false reset");
                helper.assertValueEqual(player.getPersistentData().getInt(SyncEtherEnergyPayload.CLIENT_TAG), 100, "client retains blocked strike energy");
                helper.assertTrue(player.getPersistentData().getBoolean(SyncEtherEnergyPayload.CLIENT_ARMED_TAG), "client retains blocked preparation");
                directHit(player, target, 3);
                helper.assertValueEqual(observer.payloads.size(), unchanged + 1, "successful strike sends one final update");
                helper.assertValueEqual(observer.payloads.getLast(), new SyncEtherEnergyPayload(true, 0, false), "successful strike syncs zero and clears preparation");
                helper.assertTrue(player.getPersistentData().contains(SyncEtherEnergyPayload.CLIENT_TAG), "active zero energy keeps the overlay visible");
                helper.assertValueEqual(player.getPersistentData().getInt(SyncEtherEnergyPayload.CLIENT_TAG), 0, "client bar reads zero energy");
                helper.assertFalse(player.getPersistentData().getBoolean(SyncEtherEnergyPayload.CLIENT_ARMED_TAG), "client removes the prepared highlight");
                WindStoneGameTests.setStone(player, Items.AIR);
                HANDLER.onPlayerTick(new PlayerTickEvent.Post(player));
                helper.assertValueEqual(observer.payloads.getLast(), new SyncEtherEnergyPayload(false, 0, false), "deactivation sync");
                helper.assertFalse(player.getPersistentData().contains(SyncEtherEnergyPayload.CLIENT_TAG), "deactivation removes the energy key");
                helper.assertFalse(player.getPersistentData().contains(SyncEtherEnergyPayload.CLIENT_ARMED_TAG), "deactivation removes the preparation key");
            }
            helper.succeed();
        } finally { removePlayer(player); }
    }

    @GameTest(template = "empty", batch = "ether_stone", skyAccess = true)
    public static void zeroAndAbsorbedDamageRefundTheStrikeAndDoNotGrantEnergy(GameTestHelper helper) {
        ServerPlayer player = createPlayer(helper);
        try {
            Villager target = createTarget(helper);
            prepareStrike(helper, player);
            Consumer<LivingDamageEvent.Pre> zeroDamage = event -> { if (event.getEntity() == target) event.setNewDamage(0); };
            NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, zeroDamage);
            try {
                directHit(player, target, 10);
                helper.assertValueEqual(energy(player), 100, "cancelled direct damage preserves reserve");
                helper.assertTrue(armed(player), "zero damage preserves preparation");
                hit(player, target);
                hit(player, target);
                hit(player, target);
                HANDLER.onServerTick(new ServerTickEvent.Post(() -> true, helper.getLevel().getServer()));
                helper.assertValueEqual(energy(player), 100, "zero weapon damage refunds pending strike");
                helper.assertValueEqual(target.getHealth(), 1000.0F, "zero damage preserves health");
            } finally { NeoForge.EVENT_BUS.unregister(zeroDamage); }
            target.removeEffect(AbloomModEffects.CORRUPTION);
            target.getAttribute(Attributes.MAX_ABSORPTION).setBaseValue(100);
            target.setAbsorptionAmount(100);
            directHit(player, target, 10);
            helper.assertValueEqual(target.getHealth(), 1000.0F, "absorption prevents health damage");
            helper.assertValueEqual(energy(player), 100, "fully absorbed damage preserves energy");
            helper.assertTrue(armed(player), "fully absorbed damage preserves preparation");
            target.setAbsorptionAmount(0);
            target.removeEffect(AbloomModEffects.CORRUPTION);
            directHit(player, target, 10);
            helper.assertValueEqual(energy(player), 0, "next successful hit consumes the preserved preparation");
            helper.succeed();
        } finally { removePlayer(player); }
    }

    @GameTest(template = "empty", batch = "ether_stone", skyAccess = true)
    public static void immuneTargetsDoNotConsumeEnergyOrLeakTheDamageContext(GameTestHelper helper) {
        ServerPlayer player = createPlayer(helper);
        try {
            Villager target = createTarget(helper);
            prepareStrike(helper, player);
            target.setInvulnerable(true);
            directHit(player, target, 10);
            helper.assertValueEqual(energy(player), 100, "immune target refunds strike");
            helper.assertTrue(armed(player), "immune target preserves preparation");
            helper.assertFalse(EtherStoneAbilityHandler.isApplyingEtherStrike(), "context restored after immune hit");
            target.setInvulnerable(false);
            target.removeEffect(AbloomModEffects.CORRUPTION);
            directHit(player, target, 10);
            helper.assertValueEqual(energy(player), 0, "next valid hit consumes energy");
            helper.succeed();
        } finally { removePlayer(player); }
    }

    @GameTest(template = "empty", batch = "ether_stone", skyAccess = true)
    public static void fireEnchantmentOverridesNeverGrantEtherEnergyOrTriggerEtherStrike(GameTestHelper helper) {
        ServerPlayer player = createPlayer(helper);
        try {
            Villager target = createTarget(helper);
            prepareStrike(helper, player);
            player.getMainHandItem().enchant(player.level().holderOrThrow(Enchantments.FIRE_ASPECT), 1);
            for (int stage = 0; stage < 4; stage++) hit(player, target);
            helper.assertValueEqual(energy(player), 100, "resolved fire hits do not consume or restore ether energy");
            helper.assertTrue(armed(player), "resolved fire hits preserve preparation");
            helper.assertValueEqual(ElementDamageHandler.getElementPoints(target, ElementType.ETHER), 0, "no ether RP with fire override");
            helper.assertFalse(target.hasEffect(AbloomModEffects.CORRUPTION), "fire override cannot trigger ether resonance");
            helper.succeed();
        } finally { removePlayer(player); }
    }

    @GameTest(template = "empty", batch = "ether_stone", skyAccess = true)
    public static void etherPassiveWorksWithOtherElementalWeaponsAndRejectsOwnPets(GameTestHelper helper) {
        ServerPlayer player = createPlayer(helper);
        ServerPlayer other = createPlayer(helper);
        try {
            Villager target = createTarget(helper);
            restoreEnergy(player, 0);
            restoreEnergy(other, 0);
            // beta.40's creation helper discards CustomData.update's returned value.
            CompoundTag elementalData = new CompoundTag();
            elementalData.putString("element_type", "ETHER");
            elementalData.putFloat("accum_points", 3);
            ItemStack otherWeapon = new ItemStack(Items.STICK);
            otherWeapon.set(DataComponents.CUSTOM_DATA, CustomData.of(elementalData));
            player.setItemSlot(EquipmentSlot.MAINHAND, otherWeapon);
            helper.assertValueEqual(ElementDamageHandler.getEffectiveElementType(otherWeapon), ElementType.ETHER, "test weapon actually has an ether component");
            hit(player, target);
            helper.assertValueEqual(energy(player), 10, "ether hit with another weapon restores energy");
            ElementDamageHandler.triggerShatteredResonanceExplosion(target, ElementType.ETHER, 1, 0, other);
            helper.assertValueEqual(energy(player), 10, "another player's resonance");
            helper.assertValueEqual(energy(other), 50, "resonance owner receives energy");
            var pet = helper.spawn(EntityType.WOLF, new BlockPos(2, 1, 5));
            pet.tame(player);
            ElementDamageHandler.triggerShatteredResonanceExplosion(pet, ElementType.ETHER, 1, 0, player);
            helper.assertValueEqual(energy(player), 10, "own pet cannot provide energy");
            WindStoneGameTests.setStone(player, Items.AIR);
            ElementDamageHandler.triggerShatteredResonanceExplosion(target, ElementType.ETHER, 1, 0, player);
            helper.assertValueEqual(energy(player), 0, "no passive without stone");
            WindStoneGameTests.setStone(player, Kots3Items.ETHER_STONE.get());
            player.setGameMode(GameType.SPECTATOR);
            ElementDamageHandler.triggerShatteredResonanceExplosion(target, ElementType.ETHER, 1, 0, player);
            helper.assertValueEqual(energy(player), 0, "spectator cannot earn energy");
            helper.succeed();
        } finally { removePlayer(player); removePlayer(other); }
    }

    @GameTest(template = "empty", batch = "ether_stone", skyAccess = true)
    public static void dimensionBonusesUseOnlyTheirBranchAndPreserveOtherSources(GameTestHelper helper) {
        for (var dimension : List.of(Level.OVERWORLD, Level.NETHER, Level.END)) {
            ServerPlayer player = createPlayer(helper, helper.getLevel().getServer().getLevel(dimension));
            try {
                player.getAttribute(AbloomModAttributes.ETHER_DMG_BONUS).setBaseValue(0.1);
                player.getAttribute(AbloomModAttributes.RESONANCE_FREQUENCY_BONUS).setBaseValue(10);
                player.getAttribute(AbloomModAttributes.RESONANCE_ACCUMULATION_BUILDUP).setBaseValue(0.2);
                player.getAttribute(AbloomModAttributes.CRIT_CHANCE).setBaseValue(0.1);
                HANDLER.onDimensionChange(new PlayerEvent.PlayerChangedDimensionEvent(player, Level.OVERWORLD, dimension));
                for (int tick = 0; tick < 20; tick++) HANDLER.onPlayerTick(new PlayerTickEvent.Post(player));
                boolean overworld = dimension.equals(Level.OVERWORLD);
                assertClose(helper, player.getAttributeValue(AbloomModAttributes.ETHER_DMG_BONUS), overworld ? 0.35 : 0.4, "dimension ether bonus");
                assertClose(helper, player.getAttributeValue(AbloomModAttributes.RESONANCE_ACCUMULATION_BUILDUP), overworld ? 0.6 : 0.2, "dimension buildup");
                assertClose(helper, player.getAttributeValue(AbloomModAttributes.CRIT_CHANCE), overworld ? 0.1 : 0.18, "dimension critical chance");
                assertClose(helper, player.getAttributeValue(AbloomModAttributes.RESONANCE_FREQUENCY_BONUS), 55, "frequency always adds forty five");
                WindStoneGameTests.setStone(player, Items.AIR);
                HANDLER.onPlayerTick(new PlayerTickEvent.Post(player));
                assertClose(helper, player.getAttributeValue(AbloomModAttributes.ETHER_DMG_BONUS), 0.1, "other ether damage source remains");
                assertClose(helper, player.getAttributeValue(AbloomModAttributes.RESONANCE_ACCUMULATION_BUILDUP), 0.2, "other buildup source remains");
                assertClose(helper, player.getAttributeValue(AbloomModAttributes.CRIT_CHANCE), 0.1, "other critical source remains");
                assertClose(helper, player.getAttributeValue(AbloomModAttributes.RESONANCE_FREQUENCY_BONUS), 10, "other frequency source remains");
            } finally { removePlayer(player); }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "ether_stone", skyAccess = true)
    public static void nestedDirectDamageAndExceptionsRestoreTheOuterContext(GameTestHelper helper) {
        ServerPlayer player = createPlayer(helper);
        try {
            Villager target = createTarget(helper);
            Villager nested = createTarget(helper);
            prepareStrike(helper, player);
            Consumer<LivingDamageEvent.Pre> nestedDamage = event -> {
                if (event.getEntity() != target) return;
                ElementDamageHandler.dealElementDamage(nested, ElementType.ETHER, 1, 0.0F, player, false);
                helper.assertTrue(EtherStoneAbilityHandler.isApplyingEtherStrike(target, player), "outer strike context restored after nested hit");
                helper.assertValueEqual(energy(player), 100, "an unresolved reservation is not written to persistent data");
            };
            NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, nestedDamage);
            try { directHit(player, target, 3); }
            finally { NeoForge.EVENT_BUS.unregister(nestedDamage); }
            helper.assertValueEqual(energy(player), 0, "confirmed outer strike clears the reserve without triggering a second strike");
            helper.assertFalse(EtherStoneAbilityHandler.isApplyingEtherStrike(), "context clear after both hits");
            restoreEnergy(player, 100);
            prepareStrike(helper, player);
            RuntimeException expected = new RuntimeException("test callback failure");
            try {
                EtherStoneAbilityHandler.trackDirectDamage(target, ElementType.ETHER, player, 10, () -> { throw expected; });
                throw new AssertionError("Expected callback failure");
            } catch (RuntimeException failure) {
                helper.assertTrue(failure == expected, "original exception preserved");
            }
            helper.assertValueEqual(energy(player), 100, "exception refunds reservation");
            helper.assertTrue(armed(player), "exception preserves preparation");
            helper.assertFalse(EtherStoneAbilityHandler.isApplyingEtherStrike(), "exception restores context");
            helper.succeed();
        } finally { removePlayer(player); }
    }

    @GameTest(template = "empty", batch = "ether_stone", skyAccess = true)
    public static void nestedOtherElementsCannotInheritAnEtherStrike(GameTestHelper helper) {
        ServerPlayer player = createPlayer(helper);
        ServerPlayer other = createPlayer(helper);
        try {
            Villager target = createTarget(helper);
            Villager nested = createTarget(helper);
            prepareStrike(helper, player);
            player.getAttribute(AbloomModAttributes.CRIT_CHANCE).setBaseValue(-1);
            player.getAttribute(AbloomModAttributes.RESONANCE_CRIT_CHANCE).setBaseValue(1);
            player.getAttribute(AbloomModAttributes.RESONANCE_CRIT_DMG).setBaseValue(0.5);
            other.getAttribute(AbloomModAttributes.RESONANCE_CRIT_CHANCE).setBaseValue(0);
            restoreEnergy(other, 0);
            Consumer<LivingDamageEvent.Pre> nestedDamage = event -> {
                if (event.getEntity() != target) return;
                ElementDamageHandler.dealElementDamage(nested, ElementType.FIRE, 10, 7, player, false);
                helper.assertTrue(EtherStoneAbilityHandler.isApplyingEtherStrike(target, player), "context restored after other element");
                helper.assertValueEqual(ElementDamageHandler.getElementPoints(nested, ElementType.FIRE), 7, "nested fire retains its RP");
                assertClose(helper, 1000 - nested.getHealth(), 10, "nested fire uses weapon critical rules");
                nested.invulnerableTime = 0;
                ElementDamageHandler.dealElementDamage(nested, ElementType.ETHER, 1, 3, other, false);
                helper.assertValueEqual(energy(other), 10, "other player's hit has its own context");
                helper.assertValueEqual(ElementDamageHandler.getElementPoints(nested, ElementType.ETHER), 3, "other player's RP are not suppressed");
                helper.assertTrue(EtherStoneAbilityHandler.isApplyingEtherStrike(target, player), "context restored after other attacker");
                helper.assertValueEqual(energy(player), 100, "outer reservation remains uncommitted");
            };
            NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, nestedDamage);
            try { directHit(player, target, 10); }
            finally { NeoForge.EVENT_BUS.unregister(nestedDamage); }
            helper.assertValueEqual(energy(player), 0, "outer strike consumes energy without awarding itself energy");
            helper.assertFalse(EtherStoneAbilityHandler.isApplyingEtherStrike(), "context clear after outer strike");
            helper.succeed();
        } finally { removePlayer(player); removePlayer(other); }
    }

    @GameTest(template = "empty", batch = "ether_stone", skyAccess = true)
    public static void shatteredStrikeUsesAbloomsResonanceCriticalAttributes(GameTestHelper helper) {
        ServerPlayer player = createPlayer(helper);
        try {
            Villager target = createTarget(helper);
            player.getAttribute(AbloomModAttributes.RESONANCE_CRIT_CHANCE).setBaseValue(1);
            player.getAttribute(AbloomModAttributes.RESONANCE_CRIT_DMG).setBaseValue(0.5);
            prepareStrike(helper, player);
            directHit(player, target, 3);
            assertClose(helper, 1000 - target.getHealth(), 10 * 1.25 * 4.65 * 1.5,
                    "Abloom applies the resonance critical multiplier once per shattered strike");
            helper.assertValueEqual(energy(player), 0, "critical strike clears energy once");
            helper.succeed();
        } finally { removePlayer(player); }
    }

    @GameTest(template = "empty", batch = "ether_player_attack", skyAccess = true, timeoutTicks = 140)
    public static void fullyChargedGlaiveAttacksUseElevenDamageAndOnePointZeroFiveSpeed(GameTestHelper helper) {
        var profile = new GameProfile(UUID.randomUUID(), "Kots-Ether-Attack");
        ServerPlayer player = new ServerPlayer(helper.getLevel().getServer(), helper.getLevel(), profile, ClientInformation.createDefault());
        player.connection = FakePlayerFactory.get(helper.getLevel(), profile).connection;
        player.setGameMode(GameType.SURVIVAL);
        Vec3 origin = helper.absoluteVec(new Vec3(1.5, 1.5, 1.5));
        player.setPos(origin);
        player.setNoGravity(true);
        WindStoneGameTests.setStone(player, Kots3Items.ETHER_STONE.get());
        player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Kots3Items.ETHER_GLAIVE.get()));
        player.getAttribute(AbloomModAttributes.CRIT_CHANCE).setBaseValue(-1);
        player.getAttribute(AbloomModAttributes.RESONANCE_CRIT_CHANCE).setBaseValue(0);
        helper.getLevel().addNewPlayer(player);
        prepareStrike(helper, player);
        Villager target = createTarget(helper);
        for (int tick = 1; tick <= 100; tick++) helper.runAtTickTime(tick, player::doTick);
        double[] damage = {4.95, 11.55, 65.896875, 79.646875};
        for (int stage = 0; stage < damage.length; stage++) {
            final int hit = stage;
            helper.runAtTickTime(25 + stage * 25, () -> {
                try {
                    player.setPos(origin);
                    assertClose(helper, player.getAttributeValue(Attributes.ATTACK_DAMAGE), 11, "equipped glaive damage");
                    assertClose(helper, player.getAttributeValue(Attributes.ATTACK_SPEED), 1.05, "equipped glaive speed");
                    helper.assertTrue(player.getAttackStrengthScale(0.5F) > 0.99F,
                            "fully charged glaive hit " + (hit + 1) + ": " + player.getAttackStrengthScale(0.5F));
                    player.attack(target);
                    assertClose(helper, 1000 - target.getHealth(), damage[hit], "real attack damage after hit " + (hit + 1));
                    target.removeEffect(AbloomModEffects.CORRUPTION);
                    if (hit == 3) {
                        helper.assertValueEqual(energy(player), 10, "one prepared strike followed by one ordinary ether hit");
                        helper.succeed();
                    }
                } catch (RuntimeException | Error failure) {
                    if (hit != 3) removePlayer(player);
                    throw failure;
                } finally { if (hit == 3) removePlayer(player); }
            });
        }
    }

    @GameTest(template = "empty", batch = "ether_stone", skyAccess = true)
    public static void energySurvivesRelogWeaponChangeDimensionChangeAndEndCloning(GameTestHelper helper) {
        ServerPlayer player = createPlayer(helper);
        ServerPlayer clone = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "Kots-Ether-Clone"));
        try {
            Villager target = createTarget(helper);
            restoreEnergy(player, 50);
            directHit(player, target, 0);
            HANDLER.onPlayerLogout(new PlayerEvent.PlayerLoggedOutEvent(player));
            HANDLER.onPlayerLogin(new PlayerEvent.PlayerLoggedInEvent(player));
            helper.assertValueEqual(energy(player), 60, "relogin preserves reserve");
            player.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            HANDLER.onDimensionChange(new PlayerEvent.PlayerChangedDimensionEvent(player, Level.NETHER, player.level().dimension()));
            helper.assertValueEqual(energy(player), 60, "dimension and weapon changes preserve reserve");
            HANDLER.onPlayerClone(new PlayerEvent.Clone(clone, player, false));
            WindStoneGameTests.setStone(clone, Kots3Items.ETHER_STONE.get());
            HANDLER.onPlayerTick(new PlayerTickEvent.Post(clone));
            helper.assertValueEqual(energy(clone), 60, "End clone retains reserve");
            ElementDamageHandler.triggerShatteredResonanceExplosion(target, ElementType.ETHER, 1, 0, clone);
            helper.assertValueEqual(energy(clone), 110, "clone gains its own energy");
            helper.assertValueEqual(energy(player), 60, "clone state is independent");
            WindStoneGameTests.setStone(player, Items.AIR);
            HANDLER.onPlayerTick(new PlayerTickEvent.Post(player));
            helper.assertFalse(player.getPersistentData().contains("Kots3EtherState"), "removal clears reserve");
            WindStoneGameTests.setStone(player, Kots3Items.ETHER_STONE.get());
            HANDLER.onPlayerTick(new PlayerTickEvent.Post(player));
            helper.assertValueEqual(energy(player), 100, "new activation starts at one hundred");
            helper.succeed();
        } finally { removePlayer(player); removePlayer(clone); }
    }

    @GameTest(template = "empty", batch = "ether_stone", skyAccess = true)
    public static void deathClearsEnergyAndBonusesWithBothKeepInventoryValues(GameTestHelper helper) {
        ServerPlayer player = createPlayer(helper);
        ServerPlayer clone = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "Kots-Ether-Clone"));
        var rule = helper.getLevel().getGameRules().getRule(GameRules.RULE_KEEPINVENTORY);
        boolean previous = rule.get();
        try {
            for (boolean keep : new boolean[]{false, true}) {
                rule.set(keep, helper.getLevel().getServer());
                restoreEnergy(player, 120);
                prepareStrike(helper, player);
                HANDLER.onPlayerDeath(new LivingDeathEvent(player, player.damageSources().generic()));
                helper.assertFalse(player.getPersistentData().contains("Kots3EtherState"), "death clears saved energy");
                assertClose(helper, player.getAttributeValue(AbloomModAttributes.ETHER_DMG_BONUS), 0, "death removes ether bonus");
                assertClose(helper, player.getAttributeValue(AbloomModAttributes.RESONANCE_FREQUENCY_BONUS), 0, "death removes frequency");
                HANDLER.onPlayerClone(new PlayerEvent.Clone(clone, player, true));
                WindStoneGameTests.setStone(clone, Kots3Items.ETHER_STONE.get());
                HANDLER.onPlayerTick(new PlayerTickEvent.Post(clone));
                helper.assertValueEqual(energy(clone), 100, "respawn starts at one hundred, keepInventory=" + keep);
                helper.assertFalse(armed(clone), "death clone does not preserve preparation");
                HANDLER.onPlayerLogout(new PlayerEvent.PlayerLoggedOutEvent(clone));
            }
            helper.succeed();
        } finally { rule.set(previous, helper.getLevel().getServer()); removePlayer(player); removePlayer(clone); }
    }

    @GameTest(template = "empty", batch = "ether_stone", skyAccess = true)
    public static void etherEquipmentRestoresArmorAndSwapsWithEveryOtherElement(GameTestHelper helper) {
        ServerPlayer player = createPlayer(helper);
        try {
            player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
            player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
            for (Item stone : List.of(Kots3Items.FIRE_STONE.get(), Kots3Items.AIR_STONE.get(), Kots3Items.EARTH_STONE.get(), Kots3Items.WATER_STONE.get())) {
                WindStoneGameTests.setStone(player, Kots3Items.ETHER_STONE.get());
                EQUIPMENT.onPlayerTick(new PlayerTickEvent.Post(player));
                helper.assertTrue(player.getItemBySlot(EquipmentSlot.HEAD).is(Kots3Items.ETHER_ARMOR_HELMET.get()), "ether armor equipped");
                player.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Kots3Items.ETHER_GLAIVE.get()));
                WindStoneGameTests.setStone(player, stone);
                EQUIPMENT.onPlayerTick(new PlayerTickEvent.Post(player));
                helper.assertValueEqual(player.getInventory().countItem(Kots3Items.ETHER_GLAIVE.get()), 0, "outgoing glaives removed");
                helper.assertTrue(player.getOffhandItem().isEmpty(), "offhand glaive removed");
            }
            WindStoneGameTests.setStone(player, Items.AIR);
            EQUIPMENT.onPlayerTick(new PlayerTickEvent.Post(player));
            helper.assertTrue(player.getItemBySlot(EquipmentSlot.HEAD).is(Items.IRON_HELMET), "original helmet restored");
            helper.assertTrue(player.getItemBySlot(EquipmentSlot.CHEST).is(Items.DIAMOND_CHESTPLATE), "original chestplate restored");
            helper.succeed();
        } finally { removePlayer(player); }
    }

    @GameTest(template = "empty", batch = "ether_stone", skyAccess = true)
    public static void deathDropsOriginalArmorOnceAndClonesKeepAnIndependentCopy(GameTestHelper helper) {
        ServerPlayer player = createPlayer(helper);
        ServerPlayer clone = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "Kots-Ether-Clone"));
        var rule = helper.getLevel().getGameRules().getRule(GameRules.RULE_KEEPINVENTORY);
        boolean previous = rule.get();
        try {
            player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
            EQUIPMENT.onPlayerTick(new PlayerTickEvent.Post(player));
            for (boolean death : new boolean[]{false, true}) {
                rule.set(death, helper.getLevel().getServer());
                EQUIPMENT.onPlayerClone(new PlayerEvent.Clone(clone, player, death));
                clone.setItemSlot(EquipmentSlot.HEAD, player.getItemBySlot(EquipmentSlot.HEAD).copy());
                EQUIPMENT.onPlayerTick(new PlayerTickEvent.Post(clone));
                helper.assertTrue(clone.getItemBySlot(EquipmentSlot.HEAD).is(Items.IRON_HELMET), "clone restores original armor");
                helper.assertTrue(player.getPersistentData().contains("Kots3EtherOriginalArmor"), "original saved armor retained independently");
            }
            rule.set(false, helper.getLevel().getServer());
            List<ItemEntity> drops = new ArrayList<>();
            for (Item item : List.of(Kots3Items.ETHER_GLAIVE.get(), Kots3Items.ETHER_ARMOR_HELMET.get())) {
                drops.add(new ItemEntity(player.level(), player.getX(), player.getY(), player.getZ(), new ItemStack(item)));
            }
            player.getInventory().clearContent();
            var event = new LivingDropsEvent(player, player.damageSources().generic(), drops, false);
            EQUIPMENT.onPlayerDeath(event);
            EQUIPMENT.onPlayerDeath(event);
            helper.assertValueEqual(drops.size(), 2, "only stone and original helmet drop once");
            helper.assertValueEqual(drops.stream().filter(item -> item.getItem().is(Items.IRON_HELMET)).count(), 1L, "original helmet drop");
            helper.assertValueEqual(drops.stream().filter(item -> item.getItem().is(Kots3Items.ETHER_STONE.get())).count(), 1L, "ether stone drop");
            EQUIPMENT.onPlayerClone(new PlayerEvent.Clone(clone, player, true));
            helper.assertFalse(clone.getPersistentData().contains("Kots3EtherOriginalArmor"), "consumed armor cannot be cloned");
            helper.succeed();
        } finally { rule.set(previous, helper.getLevel().getServer()); removePlayer(player); removePlayer(clone); }
    }

    @GameTest(template = "empty", batch = "ether_stone", skyAccess = true)
    public static void glaiveTransferAndUntrackedEquipmentFollowTheCommonRestrictions(GameTestHelper helper) {
        ServerPlayer player = createPlayer(helper);
        try {
            ItemStack glaive = player.getMainHandItem();
            player.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            var toss = new ItemTossEvent(new ItemEntity(player.level(), player.getX(), player.getY(), player.getZ(), glaive), player);
            EQUIPMENT.onItemToss(toss);
            helper.assertTrue(toss.isCanceled(), "glaive toss cancelled");
            helper.assertValueEqual(player.getInventory().countItem(Kots3Items.ETHER_GLAIVE.get()), 1, "glaive returned");
            glaive = new ItemStack(Kots3Items.ETHER_GLAIVE.get());
            helper.assertFalse(new Slot(new SimpleContainer(1), 0, 0, 0).mayPlace(glaive), "external container rejects glaive");
            helper.assertTrue(new Slot(player.getInventory(), 0, 0, 0).mayPlace(glaive), "player inventory accepts glaive");
            player.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Kots3Items.ETHER_GLAIVE.get()));
            for (var target : List.of(new ItemFrame(player.level(), player.blockPosition(), Direction.NORTH),
                    new ArmorStand(player.level(), player.getX(), player.getY(), player.getZ()))) {
                var interact = new PlayerInteractEvent.EntityInteract(player, InteractionHand.OFF_HAND, target);
                EQUIPMENT.onEntityInteract(interact);
                helper.assertTrue(interact.isCanceled(), "decoration rejects glaive");
            }
            ItemStack helmet = new ItemStack(Kots3Items.ETHER_ARMOR_HELMET.get());
            ItemStack storedBoots = new ItemStack(Kots3Items.ETHER_ARMOR_BOOTS.get());
            player.setItemSlot(EquipmentSlot.HEAD, helmet);
            WindStoneGameTests.setStone(player, Items.AIR);
            glaive.getItem().inventoryTick(glaive, player.level(), player, 0, true);
            helmet.getItem().inventoryTick(helmet, player.level(), player, 0, false);
            storedBoots.getItem().inventoryTick(storedBoots, player.level(), player, 8, false);
            helper.assertTrue(glaive.isEmpty(), "untracked glaive removed");
            helper.assertTrue(player.getItemBySlot(EquipmentSlot.HEAD).isEmpty(), "untracked equipped armor removed");
            helper.assertFalse(storedBoots.isEmpty(), "unequipped armor remains");
            EQUIPMENT.onPlayerLogin(new PlayerEvent.PlayerLoggedInEvent(player));
            helper.assertTrue(player.getOffhandItem().isEmpty(), "login cleans stale offhand glaive");
            helper.succeed();
        } finally { removePlayer(player); }
    }
}
