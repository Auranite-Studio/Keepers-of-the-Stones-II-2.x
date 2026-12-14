package com.auranite.keepersofthestonesthree.dungeon.client.model;

import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.resources.ResourceLocation;

// Geometry exported from Blockbench.
public final class CursedSquireModel {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ResourceLocation.parse("kots:cursed_squire"), "main");

    public static LayerDefinition createBodyLayer() {
        MeshDefinition meshdefinition = new MeshDefinition();
        PartDefinition partdefinition = meshdefinition.getRoot();
        PartDefinition bone = partdefinition.addOrReplaceChild("bone", CubeListBuilder.create(), PartPose.offset(0.0F, 24.0F, -1.0F));
        PartDefinition bone8 = bone.addOrReplaceChild("bone8", CubeListBuilder.create().texOffs(21, 16).addBox(-3.5F, 0.0F, -2.0F, 7.0F, 2.0F, 0.0F, new CubeDeformation(0.0F)).texOffs(22, 23)
                .addBox(-3.5F, -2.0F, -2.0F, 7.0F, 2.0F, 4.0F, new CubeDeformation(0.0F)).texOffs(0, 16).addBox(-4.0F, -8.0F, -2.5F, 8.0F, 6.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -9.0F, 1.0F));
        PartDefinition bone4 = bone8.addOrReplaceChild("bone4", CubeListBuilder.create().texOffs(12, 27).addBox(-0.5F, -2.0F, -1.5F, 3.0F, 10.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offset(4.5F, -6.0F, 0.0F));
        PartDefinition bone5 = bone8.addOrReplaceChild("bone5",
                CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.0F)).texOffs(0, 0).addBox(-6.0F, -5.0F, -1.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.0F)).texOffs(24, 0)
                        .addBox(-1.0F, -10.0F, -1.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.0F)).texOffs(0, 4).addBox(4.0F, -5.0F, -1.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.0F)),
                PartPose.offset(0.0F, -8.0F, 0.0F));
        PartDefinition bone3 = bone8.addOrReplaceChild("bone3", CubeListBuilder.create().texOffs(0, 27).addBox(-2.5F, -2.0F, -1.0F, 3.0F, 10.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offset(-4.5F, -6.0F, -0.5F));
        PartDefinition bone2 = bone3.addOrReplaceChild("bone2",
                CubeListBuilder.create().texOffs(56, 61).addBox(-2.0607F, -0.2322F, -1.0F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)).texOffs(44, 60).addBox(-1.0607F, -1.2322F, -1.0F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F)).texOffs(28, 57)
                        .addBox(-0.0607F, -5.2322F, -1.0F, 1.0F, 6.0F, 1.0F, new CubeDeformation(0.0F)).texOffs(36, 58).addBox(0.9393F, -5.2322F, -1.0F, 1.0F, 5.0F, 1.0F, new CubeDeformation(0.0F)).texOffs(8, 55)
                        .addBox(1.9393F, -6.2322F, -1.0F, 1.0F, 8.0F, 1.0F, new CubeDeformation(0.0F)).texOffs(0, 54).addBox(2.9393F, -7.2322F, -1.0F, 1.0F, 9.0F, 1.0F, new CubeDeformation(0.0F)).texOffs(4, 54)
                        .addBox(3.9393F, -8.2322F, -1.0F, 1.0F, 9.0F, 1.0F, new CubeDeformation(0.0F)).texOffs(12, 56).addBox(4.9393F, -9.2322F, -1.0F, 1.0F, 7.0F, 1.0F, new CubeDeformation(0.0F)).texOffs(20, 56)
                        .addBox(5.9393F, -10.2322F, -1.0F, 1.0F, 7.0F, 1.0F, new CubeDeformation(0.0F)).texOffs(16, 56).addBox(6.9393F, -11.2322F, -1.0F, 1.0F, 7.0F, 1.0F, new CubeDeformation(0.0F)).texOffs(24, 57)
                        .addBox(7.9393F, -11.2322F, -1.0F, 1.0F, 6.0F, 1.0F, new CubeDeformation(0.0F)).texOffs(32, 58).addBox(8.9393F, -11.2322F, -1.0F, 1.0F, 5.0F, 1.0F, new CubeDeformation(0.0F)).texOffs(40, 59)
                        .addBox(9.9393F, -11.2322F, -1.0F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)).texOffs(52, 61).addBox(-2.0607F, -4.2322F, -1.0F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)).texOffs(48, 60)
                        .addBox(-1.0607F, -5.2322F, -1.0F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(-0.5F, 6.5F, 0.5F, 1.5708F, 0.7854F, 1.5708F));
        PartDefinition bone7 = bone.addOrReplaceChild("bone7", CubeListBuilder.create().texOffs(32, 0).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 9.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offset(-1.5F, -9.0F, 1.0F));
        PartDefinition bone6 = bone.addOrReplaceChild("bone6", CubeListBuilder.create().texOffs(24, 29).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 9.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offset(1.5F, -9.0F, 1.0F));
        return LayerDefinition.create(meshdefinition, 64, 64);
    }
}
