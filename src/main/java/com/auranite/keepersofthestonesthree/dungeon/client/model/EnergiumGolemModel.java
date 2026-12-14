package com.auranite.keepersofthestonesthree.dungeon.client.model;

import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.resources.ResourceLocation;

// Geometry exported from Blockbench.
public final class EnergiumGolemModel {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ResourceLocation.parse("kots:energium_golem"), "main");

    public static LayerDefinition createBodyLayer() {
        MeshDefinition meshdefinition = new MeshDefinition();
        PartDefinition partdefinition = meshdefinition.getRoot();
        PartDefinition boss = partdefinition.addOrReplaceChild("boss", CubeListBuilder.create(), PartPose.offset(0.0F, 24.0F, 0.0F));
        PartDefinition body = boss.addOrReplaceChild("body", CubeListBuilder.create().texOffs(64, 0).addBox(-12.0F, -32.0F, -10.0F, 24.0F, 19.0F, 20.0F, new CubeDeformation(0.0F)).texOffs(96, 96)
                .addBox(-10.0F, -13.0F, -8.0F, 20.0F, 16.0F, 16.0F, new CubeDeformation(0.0F)).texOffs(48, 0).addBox(-5.0F, -28.0F, -11.0F, 10.0F, 9.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -19.0F, 0.0F));
        PartDefinition hand1 = body.addOrReplaceChild("hand1", CubeListBuilder.create().texOffs(48, 48).addBox(-4.0F, -3.0F, -8.0F, 16.0F, 48.0F, 16.0F, new CubeDeformation(0.0F)), PartPose.offset(16.0F, -27.0F, 0.0F));
        PartDefinition hand2 = body.addOrReplaceChild("hand2", CubeListBuilder.create().texOffs(0, 0).addBox(-12.0F, -3.0F, -8.0F, 16.0F, 48.0F, 16.0F, new CubeDeformation(0.0F)), PartPose.offset(-16.0F, -27.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 98).addBox(-7.0F, -14.0F, -7.0F, 14.0F, 14.0F, 14.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -32.0F, 0.0F));
        PartDefinition leg1 = boss.addOrReplaceChild("leg1", CubeListBuilder.create().texOffs(0, 64).addBox(-6.0F, 0.0F, -4.0F, 8.0F, 16.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offset(8.0F, -16.0F, 0.0F));
        PartDefinition leg2 = boss.addOrReplaceChild("leg2", CubeListBuilder.create().texOffs(96, 39).addBox(-2.0F, 0.0F, -4.0F, 8.0F, 16.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offset(-8.0F, -16.0F, 0.0F));
        return LayerDefinition.create(meshdefinition, 256, 256);
    }
}
