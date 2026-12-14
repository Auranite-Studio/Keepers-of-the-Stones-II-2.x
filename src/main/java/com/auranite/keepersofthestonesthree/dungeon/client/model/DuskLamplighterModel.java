package com.auranite.keepersofthestonesthree.dungeon.client.model;

import net.minecraft.client.model.geom.*;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.resources.ResourceLocation;

// Blockbench export from docs/cursed-mobs/dusk/dusk_lamplighter.bbmodel
public final class DuskLamplighterModel {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ResourceLocation.parse("kots:cursed_lamplighter"), "main");

    public static LayerDefinition createBodyLayer() {
        MeshDefinition meshdefinition = new MeshDefinition();
        PartDefinition partdefinition = meshdefinition.getRoot();

        PartDefinition root = partdefinition.addOrReplaceChild("root", CubeListBuilder.create(), PartPose.offset(0.0F, 24.0F, 0.0F));

        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-5.5F, -5.0F, -4.0F, 11.0F, 6.0F, 8.0F, new CubeDeformation(0.0F))
        .texOffs(84, 0).addBox(-5.0F, -8.0F, -3.5F, 10.0F, 8.0F, 7.0F, new CubeDeformation(0.0F))
        .texOffs(0, 22).addBox(-7.0F, -9.0F, -5.0F, 14.0F, 5.0F, 10.0F, new CubeDeformation(0.0F))
        .texOffs(97, 50).addBox(-1.5F, -7.0F, -6.0F, 3.0F, 3.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -10.0F, 0.0F));

        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create().texOffs(39, 0).addBox(-6.0F, -9.0F, -5.0F, 12.0F, 9.0F, 10.0F, new CubeDeformation(0.0F))
        .texOffs(68, 38).addBox(-5.0F, -10.0F, -3.0F, 10.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
        .texOffs(90, 50).addBox(-1.0F, -5.0F, 5.0F, 2.0F, 3.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -9.0F, -1.0F));

        PartDefinition hood_rim = head.addOrReplaceChild("hood_rim", CubeListBuilder.create().texOffs(0, 60).addBox(-6.0F, -1.0F, -1.0F, 12.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -7.0F, -5.0F));

        PartDefinition arm_left = body.addOrReplaceChild("arm_left", CubeListBuilder.create().texOffs(49, 22).addBox(-2.0F, 0.8F, -3.0F, 4.0F, 7.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offset(7.0F, -7.0F, 0.0F));

        PartDefinition wrist_left = arm_left.addOrReplaceChild("wrist_left", CubeListBuilder.create().texOffs(75, 50).addBox(-1.5F, 0.0F, -2.0F, 3.0F, 3.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 7.0F, 0.0F));

        PartDefinition arm_right = body.addOrReplaceChild("arm_right", CubeListBuilder.create().texOffs(91, 22).addBox(-3.5F, -0.2F, -5.5F, 5.0F, 5.0F, 7.0F, new CubeDeformation(0.0F)), PartPose.offset(-7.0F, -7.0F, 0.0F));

        PartDefinition wrist_right = arm_right.addOrReplaceChild("wrist_right", CubeListBuilder.create().texOffs(29, 50).addBox(-3.5F, -2.0F, -3.5F, 4.0F, 4.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offset(-3.0F, 3.0F, -5.0F));

        PartDefinition lamp = wrist_right.addOrReplaceChild("lamp", CubeListBuilder.create().texOffs(27, 60).addBox(-1.5F, 0.0F, 0.0F, 3.0F, 3.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offset(-1.5F, 0.0F, -2.0F));

        PartDefinition lantern = lamp.addOrReplaceChild("lantern", CubeListBuilder.create().texOffs(43, 38).addBox(-3.0F, 2.0F, -3.0F, 6.0F, 5.0F, 6.0F, new CubeDeformation(0.0F))
        .texOffs(0, 50).addBox(-3.5F, 0.0F, -3.5F, 7.0F, 2.0F, 7.0F, new CubeDeformation(0.0F))
        .texOffs(46, 50).addBox(-3.5F, 7.0F, -3.5F, 7.0F, 1.0F, 7.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 3.0F, 0.0F));

        PartDefinition waist = body.addOrReplaceChild("waist", CubeListBuilder.create().texOffs(0, 38).addBox(-6.0F, -1.0F, -4.5F, 12.0F, 2.0F, 9.0F, new CubeDeformation(0.19F)), PartPose.offset(0.0F, 0.0F, 0.0F));

        PartDefinition leg_left = root.addOrReplaceChild("leg_left", CubeListBuilder.create(), PartPose.offset(3.0F, -9.0F, 0.0F));

        PartDefinition ankle_left = leg_left.addOrReplaceChild("ankle_left", CubeListBuilder.create().texOffs(70, 22).addBox(-2.0F, -1.0F, -3.0F, 4.0F, 6.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 4.0F, 0.0F));

        PartDefinition hem_left = leg_left.addOrReplaceChild("hem_left", CubeListBuilder.create().texOffs(0, 92).addBox(-3.0F, -2.0F, -4.0F, 6.0F, 9.0F, 8.0F, new CubeDeformation(-0.035F)), PartPose.offset(0.0F, 0.0F, 0.0F));

        PartDefinition leg_right = root.addOrReplaceChild("leg_right", CubeListBuilder.create(), PartPose.offset(-3.0F, -9.0F, 0.0F));

        PartDefinition ankle_right = leg_right.addOrReplaceChild("ankle_right", CubeListBuilder.create().texOffs(70, 22).addBox(-2.0F, -1.0F, -3.0F, 4.0F, 6.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 4.0F, 0.0F));

        PartDefinition hem_right = leg_right.addOrReplaceChild("hem_right", CubeListBuilder.create().texOffs(32, 92).addBox(-3.0F, -2.0F, -4.0F, 6.0F, 9.0F, 8.0F, new CubeDeformation(-0.035F)), PartPose.offset(0.0F, 0.0F, 0.0F));

        return LayerDefinition.create(meshdefinition, 128, 128);
    }
}
