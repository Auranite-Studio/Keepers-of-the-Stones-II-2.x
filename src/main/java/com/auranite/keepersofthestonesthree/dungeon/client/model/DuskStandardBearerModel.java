package com.auranite.keepersofthestonesthree.dungeon.client.model;

import net.minecraft.client.model.geom.*;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.resources.ResourceLocation;

// Blockbench export from docs/cursed-mobs/dusk/dusk_standard_bearer.bbmodel
public final class DuskStandardBearerModel {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ResourceLocation.parse("kots:cursed_standard_bearer"), "main");

    public static LayerDefinition createBodyLayer() {
        MeshDefinition meshdefinition = new MeshDefinition();
        PartDefinition partdefinition = meshdefinition.getRoot();

        PartDefinition root = partdefinition.addOrReplaceChild("root", CubeListBuilder.create(), PartPose.offset(0.0F, 24.0F, 0.0F));

        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(40, 0).addBox(-5.0F, -12.0F, -3.0F, 10.0F, 14.0F, 6.0F, new CubeDeformation(0.0F))
        .texOffs(0, 49).addBox(-6.0F, -14.0F, -4.0F, 12.0F, 8.0F, 8.0F, new CubeDeformation(0.0F))
        .texOffs(86, 66).addBox(-2.5F, -4.0F, -4.5F, 5.0F, 9.0F, 1.0F, new CubeDeformation(0.0F))
        .texOffs(0, 80).addBox(-5.5F, -5.0F, -3.5F, 11.0F, 2.0F, 7.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -14.0F, 0.0F));

        PartDefinition mantle = body.addOrReplaceChild("mantle", CubeListBuilder.create().texOffs(73, 0).addBox(-6.0F, 0.0F, 0.5F, 12.0F, 10.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -13.0F, 4.0F, 0.1571F, 0.0F, 0.0F));

        PartDefinition cape_hem = mantle.addOrReplaceChild("cape_hem", CubeListBuilder.create().texOffs(73, 10).addBox(-6.0F, 0.0F, 0.5F, 12.0F, 9.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 10.0F, 0.0F));

        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create().texOffs(41, 49).addBox(-4.5F, -8.0F, -4.0F, 9.0F, 8.0F, 8.0F, new CubeDeformation(0.0F))
        .texOffs(88, 80).addBox(-1.5F, -9.0F, -2.0F, 3.0F, 1.0F, 6.0F, new CubeDeformation(0.0F))
        .texOffs(47, 90).addBox(-4.5F, -6.0F, -5.0F, 9.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -14.0F, 0.0F));

        PartDefinition crest = head.addOrReplaceChild("crest", CubeListBuilder.create().texOffs(37, 80).addBox(-1.5F, -0.25F, 0.7F, 3.0F, 7.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -8.0F, 3.0F, 0.3142F, 0.0F, 0.0F));

        PartDefinition arm_left = body.addOrReplaceChild("arm_left", CubeListBuilder.create().texOffs(76, 49).addBox(-2.0F, -0.8F, -2.5F, 4.0F, 9.0F, 5.0F, new CubeDeformation(0.0F))
        .texOffs(95, 49).addBox(-3.0F, -3.0F, -3.5F, 6.0F, 6.0F, 7.0F, new CubeDeformation(0.0F)), PartPose.offset(8.0F, -12.0F, 0.0F));

        PartDefinition gauntlet = arm_left.addOrReplaceChild("gauntlet", CubeListBuilder.create().texOffs(0, 66).addBox(-2.5F, -1.0F, -3.0F, 5.0F, 7.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 6.0F, 0.0F));

        PartDefinition arm_right = body.addOrReplaceChild("arm_right", CubeListBuilder.create().texOffs(76, 49).addBox(-2.0F, -0.8F, -2.5F, 4.0F, 9.0F, 5.0F, new CubeDeformation(0.0F))
        .texOffs(95, 49).addBox(-3.0F, -3.0F, -3.5F, 6.0F, 6.0F, 7.0F, new CubeDeformation(0.0F)), PartPose.offset(-8.0F, -12.0F, 0.0F));

        PartDefinition grip = arm_right.addOrReplaceChild("grip", CubeListBuilder.create().texOffs(44, 66).addBox(-2.5F, -3.0F, -8.0F, 5.0F, 5.0F, 7.0F, new CubeDeformation(0.0F))
        .texOffs(71, 80).addBox(-2.0F, -2.5F, -12.0F, 4.0F, 4.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 6.0F, 0.0F));

        PartDefinition standard = grip.addOrReplaceChild("standard", CubeListBuilder.create().texOffs(0, 0).addBox(-1.0F, -26.0F, -1.0F, 2.0F, 46.0F, 2.0F, new CubeDeformation(0.0F))
        .texOffs(107, 80).addBox(-1.5F, -29.0F, -1.5F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
        .texOffs(0, 90).addBox(-17.0F, -25.0F, -1.5F, 20.0F, 2.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 0.0F, -10.0F));

        PartDefinition flag = standard.addOrReplaceChild("flag", CubeListBuilder.create().texOffs(9, 0).addBox(-7.5F, 0.0F, 0.0F, 15.0F, 8.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offset(-8.5F, -23.0F, 0.0F));

        PartDefinition flag_mid = flag.addOrReplaceChild("flag_mid", CubeListBuilder.create().texOffs(9, 8).addBox(-7.5F, 0.0F, 0.0F, 15.0F, 8.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 8.0F, 0.0F));

        PartDefinition flag_tip = flag_mid.addOrReplaceChild("flag_tip", CubeListBuilder.create().texOffs(9, 16).addBox(-7.5F, 0.0F, 0.0F, 15.0F, 9.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 8.0F, 0.0F));

        PartDefinition panel_0 = standard.addOrReplaceChild("panel_0", CubeListBuilder.create().texOffs(0, 96).addBox(-3.0F, 0.0F, 0.0F, 3.0F, 25.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offset(-1.0F, -23.0F, 0.0F));

        PartDefinition panel_1 = standard.addOrReplaceChild("panel_1", CubeListBuilder.create().texOffs(6, 96).addBox(-3.0F, 0.0F, 0.0F, 3.0F, 25.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offset(-4.0F, -23.0F, 0.0F));

        PartDefinition rolled = standard.addOrReplaceChild("rolled", CubeListBuilder.create().texOffs(42, 96).addBox(-3.0F, 0.0F, -1.5F, 3.0F, 25.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offset(-1.0F, -23.0F, 0.0F));

        PartDefinition panel_2 = standard.addOrReplaceChild("panel_2", CubeListBuilder.create().texOffs(12, 96).addBox(-3.0F, 0.0F, 0.0F, 3.0F, 25.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offset(-7.0F, -23.0F, 0.0F));

        PartDefinition panel_3 = standard.addOrReplaceChild("panel_3", CubeListBuilder.create().texOffs(18, 96).addBox(-3.0F, 0.0F, 0.0F, 3.0F, 25.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offset(-10.0F, -23.0F, 0.0F));

        PartDefinition panel_4 = standard.addOrReplaceChild("panel_4", CubeListBuilder.create().texOffs(24, 96).addBox(-3.0F, 0.0F, 0.0F, 3.0F, 25.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offset(-13.0F, -23.0F, 0.0F));

        PartDefinition leg_left = root.addOrReplaceChild("leg_left", CubeListBuilder.create().texOffs(23, 66).addBox(-2.5F, 0.0F, -2.5F, 5.0F, 7.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offset(3.0F, -14.0F, 0.0F));

        PartDefinition knee_left = leg_left.addOrReplaceChild("knee_left", CubeListBuilder.create().texOffs(69, 66).addBox(-2.0F, -1.0F, -2.0F, 4.0F, 7.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 7.0F, 0.0F));

        PartDefinition boot_left = knee_left.addOrReplaceChild("boot_left", CubeListBuilder.create().texOffs(48, 80).addBox(-2.5F, -1.0F, -4.25F, 5.0F, 3.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 5.0F, 0.0F));

        PartDefinition leg_right = root.addOrReplaceChild("leg_right", CubeListBuilder.create().texOffs(23, 66).addBox(-2.5F, 0.0F, -2.5F, 5.0F, 7.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offset(-3.0F, -14.0F, 0.0F));

        PartDefinition knee_right = leg_right.addOrReplaceChild("knee_right", CubeListBuilder.create().texOffs(69, 66).addBox(-2.0F, -1.0F, -2.0F, 4.0F, 7.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 7.0F, 0.0F));

        PartDefinition boot_right = knee_right.addOrReplaceChild("boot_right", CubeListBuilder.create().texOffs(48, 80).addBox(-2.5F, -1.0F, -4.25F, 5.0F, 3.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 5.0F, 0.0F));

        return LayerDefinition.create(meshdefinition, 128, 128);
    }
}
