package com.auranite.keepersofthestonesthree.animation.client;

import com.auranite.keepersofthestonesthree.KeepersOfTheStonesIIIMod;
import com.auranite.keepersofthestonesthree.animation.client.BedrockAnimation.PlayerAnimation;
import com.auranite.keepersofthestonesthree.animation.client.BedrockAnimation.PlayerBone;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.logging.LogUtils;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

@EventBusSubscriber(modid = KeepersOfTheStonesIIIMod.MODID, value = Dist.CLIENT)
public final class PlayerAnimations {
    private static final Map<String, PlayerAnimation> CLIPS = new HashMap<>();
    private static final Map<Player, Playback> ACTIVE = new WeakHashMap<>();

    private PlayerAnimations() {}

    @SubscribeEvent
    public static void register(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((ResourceManagerReloadListener) PlayerAnimations::reload);
    }

    private static void reload(ResourceManager manager) {
        ACTIVE.clear();
        CLIPS.clear();
        manager.listResources("bedrock_animations", id -> id.getPath().endsWith(".json")).forEach((id, resource) -> {
            try (var reader = resource.openAsReader()) {
                var animations = JsonParser.parseReader(reader).getAsJsonObject().getAsJsonObject("animations");
                animations.entrySet().forEach(entry -> CLIPS.put(id.getNamespace() + ":" + entry.getKey(),
                        new PlayerAnimation(entry.getValue().getAsJsonObject())));
            } catch (IOException | RuntimeException e) {
                LogUtils.getLogger().warn("Cannot load player animation {}", id, e);
            }
        });
    }

    public static void play(Player player, String id, boolean override, boolean firstPerson) {
        if (id.isEmpty()) {
            ACTIVE.remove(player);
            return;
        }
        PlayerAnimation clip = CLIPS.get(id);
        if (clip != null && (override || !ACTIVE.containsKey(player))) {
            ACTIVE.put(player, new Playback(clip, player.tickCount, firstPerson));
        }
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        var client = Minecraft.getInstance();
        ACTIVE.entrySet().removeIf(entry -> {
            Player player = entry.getKey();
            Playback playback = entry.getValue();
            if (player.level() != client.level || player.isRemoved() || !player.isAlive()) return true;
            float elapsed = playback.elapsed(player, 0);
            playback.sounds(player, elapsed);
            return playback.finished(elapsed);
        });
    }

    public static Playback current(Player player) {
        Playback playback = ACTIVE.get(player);
        if (playback == null) return null;
        Minecraft client = Minecraft.getInstance();
        if (!playback.firstPerson && client.player == player && client.options.getCameraType().isFirstPerson()
                && (client.screen == null || client.screen instanceof ChatScreen)) return null;
        return playback;
    }

    public static final class Playback {
        private final PlayerAnimation clip;
        private final int start;
        private final boolean firstPerson;
        private float lastSoundTime = -1;

        private Playback(PlayerAnimation clip, int start, boolean firstPerson) {
            this.clip = clip;
            this.start = start;
            this.firstPerson = firstPerson;
        }

        private float elapsed(Player player, float partialTick) {
            return Math.max(0, player.tickCount - start + partialTick) / 20f;
        }

        private boolean finished(float elapsed) {
            return !clip.loop && !clip.holdOnLastFrame && elapsed >= clip.length;
        }

        private float time(Player player, float partialTick) {
            float elapsed = elapsed(player, partialTick);
            return clip.loop && clip.length > 0 ? elapsed % clip.length : Math.min(elapsed, clip.length);
        }

        private void sounds(Player player, float elapsed) {
            if (clip.soundEffects.isEmpty() || elapsed == lastSoundTime) return;
            clip.soundEffects.forEach((time, sound) -> {
                if (time > elapsed) return;
                float occurrence = time;
                if (clip.loop && clip.length > 0) {
                    occurrence += (float) Math.floor((elapsed - time) / clip.length) * clip.length;
                }
                if (occurrence <= lastSoundTime) return;
                ResourceLocation id = ResourceLocation.tryParse(sound);
                if (id != null) BuiltInRegistries.SOUND_EVENT.getOptional(id).ifPresent(effect ->
                        player.level().playLocalSound(player.getX(), player.getY(), player.getZ(), effect,
                                SoundSource.PLAYERS, 1, 1, false));
            });
            lastSoundTime = elapsed;
        }

        public void apply(PlayerModel<?> model, Player player, float partialTick) {
            float time = time(player, partialTick);
            for (var entry : clip.bones.entrySet()) {
                ModelPart part = switch (entry.getKey()) {
                    case "torso" -> model.body;
                    case "head" -> model.head;
                    case "right_arm" -> model.rightArm;
                    case "left_arm" -> model.leftArm;
                    case "right_leg" -> model.rightLeg;
                    case "left_leg" -> model.leftLeg;
                    default -> null;
                };
                if (part == null) continue;
                PlayerBone bone = entry.getValue();
                Vec3 rotation = PlayerBone.interpolate(bone.rotations, time, player);
                if (rotation != null) part.setRotation((float) Math.toRadians(rotation.x),
                        (float) Math.toRadians(rotation.y), (float) Math.toRadians(rotation.z));
                Vec3 position = PlayerBone.interpolate(bone.positions, time, player);
                if (position != null) part.setPos(part.x + (float) position.x, part.y - (float) position.y,
                        part.z + (float) position.z);
                Vec3 scale = PlayerBone.interpolate(bone.scales, time, player);
                if (scale != null) {
                    part.xScale = (float) scale.x;
                    part.yScale = (float) scale.y;
                    part.zScale = (float) scale.z;
                }
            }
            model.leftPants.copyFrom(model.leftLeg);
            model.rightPants.copyFrom(model.rightLeg);
            model.leftSleeve.copyFrom(model.leftArm);
            model.rightSleeve.copyFrom(model.rightArm);
            model.jacket.copyFrom(model.body);
            model.hat.copyFrom(model.head);
        }

        public void applyRoot(PoseStack pose, Player player, float partialTick) {
            PlayerBone bone = clip.bones.get("body");
            if (bone == null) return;
            float time = time(player, partialTick);
            Vec3 scale = PlayerBone.interpolate(bone.scales, time, player);
            if (scale != null) pose.scale((float) scale.x, (float) scale.y, (float) scale.z);
            Vec3 position = PlayerBone.interpolate(bone.positions, time, player);
            if (position != null) pose.translate(-position.x / 16, position.y / 16 + 0.75, position.z / 16);
            Vec3 rotation = PlayerBone.interpolate(bone.rotations, time, player);
            if (rotation != null) {
                pose.mulPose(Axis.ZP.rotationDegrees((float) rotation.z));
                pose.mulPose(Axis.YP.rotationDegrees((float) -rotation.y));
                pose.mulPose(Axis.XP.rotationDegrees((float) -rotation.x));
            }
            if (position != null) pose.translate(0, -0.75, 0);
        }
    }
}
