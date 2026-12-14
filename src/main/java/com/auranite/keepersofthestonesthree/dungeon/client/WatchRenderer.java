package com.auranite.keepersofthestonesthree.dungeon.client;

import com.auranite.keepersofthestonesthree.dungeon.entity.*;
import com.auranite.keepersofthestonesthree.dungeon.entity.WatchMob.Pose;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Map;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

final class WatchRenderer<T extends WatchMob> extends MobRenderer<T, HierarchicalModel<T>> {
    private final ResourceLocation texture;
    private final ResourceLocation dark;

    WatchRenderer(EntityRendererProvider.Context context, ModelLayerLocation layer, float shadow,
                  Map<Pose, AnimationDefinition> clips) {
        super(context, new HierarchicalModel<T>() {
            private final ModelPart root = context.bakeLayer(layer);

            @Override public ModelPart root() { return root; }

            @Override
            public void setupAnim(T mob, float swing, float amount, float age, float yaw, float pitch) {
                root.getAllParts().forEach(ModelPart::resetPose);
                animate(mob.animation, clips.getOrDefault(mob.animationPose(), clips.get(Pose.IDLE)), age);
            }
        }, shadow);
        var path = layer.getModel().withPrefix("textures/entities/");
        texture = path.withSuffix(".png");
        dark = path.withSuffix("_dark.png");
        if (clips.containsKey(Pose.POUNCE)) return;
        var glow = RenderType.eyes(path.withSuffix("_glow.png"));
        addLayer(new RenderLayer<>(this) {
            @Override
            public void render(PoseStack stack, MultiBufferSource buffers, int light, T mob, float swing, float amount,
                               float partial, float age, float yaw, float pitch) {
                if (mob.isInvisible() || getTextureLocation(mob).equals(dark)) return;
                int intensity = mob.animationPose() == Pose.SWING ?
                        Math.min(255, 75 + (int) (mob.animation.getAccumulatedTime() / 600) * 90) : 255;
                getParentModel().renderToBuffer(stack, buffers.getBuffer(glow), LightTexture.FULL_BRIGHT,
                        OverlayTexture.NO_OVERLAY, 0xFF000000 | intensity * 0x010101);
            }
        });
    }

    @Override
    public ResourceLocation getTextureLocation(T mob) {
        Pose pose = mob.animationPose();
        if (mob instanceof Lamplighter && pose == Pose.DUCK || mob instanceof StandardBearer && pose != Pose.RALLY
                || mob instanceof WanderingBell && pose != Pose.SWING && pose != Pose.RING) return dark;
        return texture;
    }
}
