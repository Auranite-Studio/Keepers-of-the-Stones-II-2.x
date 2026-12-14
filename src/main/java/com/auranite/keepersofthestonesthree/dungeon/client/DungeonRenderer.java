package com.auranite.keepersofthestonesthree.dungeon.client;

import com.auranite.keepersofthestonesthree.dungeon.entity.DungeonMob;
import com.auranite.keepersofthestonesthree.dungeon.entity.DungeonMob.Motion;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

import java.util.Map;

final class DungeonRenderer<T extends DungeonMob> extends MobRenderer<T, HierarchicalModel<T>> {
    private final ResourceLocation texture;

    DungeonRenderer(EntityRendererProvider.Context context, ModelLayerLocation layer, float shadow,
                    Map<Motion, AnimationDefinition> clips) {
        super(context, new HierarchicalModel<T>() {
            private final ModelPart root = context.bakeLayer(layer);

            @Override public ModelPart root() { return root; }

            @Override
            public void setupAnim(T entity, float swing, float amount, float age, float yaw, float pitch) {
                root.getAllParts().forEach(ModelPart::resetPose);
                animate(entity.animation, clips.getOrDefault(entity.motion(), clips.get(Motion.IDLE)), age);
            }
        }, shadow);
        texture = layer.getModel().withPrefix("textures/entities/").withSuffix(".png");
    }

    @Override public ResourceLocation getTextureLocation(T entity) { return texture; }
}
