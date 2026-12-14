package com.auranite.keepersofthestonesthree.dungeon.client.model;

import net.minecraft.client.model.geom.*;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.resources.ResourceLocation;

// Blockbench export from docs/cursed-mobs/dusk/dusk_hound.bbmodel
public final class DuskHoundModel {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ResourceLocation.parse("kots:cursed_hound"), "main");

    public static LayerDefinition createBodyLayer() {
        MeshDefinition meshdefinition = new MeshDefinition();
        PartDefinition partdefinition = meshdefinition.getRoot();

        PartDefinition root = partdefinition.addOrReplaceChild("root", CubeListBuilder.create(), PartPose.offset(0.0F, 24.0F, 0.0F));

        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-3.5F, -2.75F, -6.0F, 7.0F, 6.0F, 16.0F, new CubeDeformation(0.0F))
        .texOffs(47, 0).addBox(-5.0F, -4.0F, -9.0F, 10.0F, 9.0F, 8.0F, new CubeDeformation(0.0F))
        .texOffs(75, 23).addBox(-5.5F, -3.75F, -8.5F, 11.0F, 8.0F, 3.0F, new CubeDeformation(0.0F))
        .texOffs(98, 38).addBox(-4.0F, -4.125F, -6.0F, 8.0F, 1.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -10.0F, 0.0F));

        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 23).addBox(-4.5F, -3.0F, -6.5F, 9.0F, 7.0F, 7.0F, new CubeDeformation(0.0F))
        .texOffs(0, 38).addBox(-5.0F, -4.45F, -7.5F, 10.0F, 3.0F, 7.0F, new CubeDeformation(0.0F))
        .texOffs(48, 38).addBox(-2.5F, 1.0F, -11.5F, 5.0F, 3.0F, 5.0F, new CubeDeformation(0.0F))
        .texOffs(41, 49).addBox(1.625F, 3.35F, -10.75F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
        .texOffs(41, 49).addBox(-2.625F, 3.35F, -10.75F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -1.0F, -9.0F, 0.1222F, 0.0F, 0.0F));

        PartDefinition ear_left = head.addOrReplaceChild("ear_left", CubeListBuilder.create().texOffs(89, 38).addBox(-1.0F, -5.0F, -1.0F, 2.0F, 5.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(3.0F, -3.0F, -2.0F, 0.2443F, 0.0F, 0.2094F));

        PartDefinition ear_right = head.addOrReplaceChild("ear_right", CubeListBuilder.create().texOffs(89, 38).addBox(-1.0F, -5.0F, -1.0F, 2.0F, 5.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-3.0F, -3.0F, -2.0F, 0.2443F, 0.0F, -0.2094F));

        PartDefinition lower_jaw = head.addOrReplaceChild("lower_jaw", CubeListBuilder.create().texOffs(17, 49).addBox(-2.0F, 0.0F, -4.0F, 4.0F, 1.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 4.0F, -6.5F));

        PartDefinition fore_left = body.addOrReplaceChild("fore_left", CubeListBuilder.create().texOffs(33, 23).addBox(-2.5F, -3.0F, -2.5F, 5.0F, 6.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offset(4.0F, 0.0F, -5.0F));

        PartDefinition elbow_left = fore_left.addOrReplaceChild("elbow_left", CubeListBuilder.create().texOffs(35, 38).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 7.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 3.0F, 0.0F));

        PartDefinition forepaw_left = elbow_left.addOrReplaceChild("forepaw_left", CubeListBuilder.create().texOffs(0, 49).addBox(-2.0F, -0.5F, -3.0F, 4.0F, 2.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 5.5F, 0.0F));

        PartDefinition rear_left = body.addOrReplaceChild("rear_left", CubeListBuilder.create().texOffs(56, 23).addBox(-2.0F, -2.0F, -2.5F, 4.0F, 7.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offset(3.0F, 0.0F, 7.0F));

        PartDefinition hock_left = rear_left.addOrReplaceChild("hock_left", CubeListBuilder.create().texOffs(69, 38).addBox(-1.5F, -0.5F, -1.25F, 3.0F, 5.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 4.5F, 0.5F));

        PartDefinition hindpaw_left = hock_left.addOrReplaceChild("hindpaw_left", CubeListBuilder.create().texOffs(0, 49).addBox(-2.0F, -0.5F, -2.5F, 4.0F, 2.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 4.0F, 0.0F));

        PartDefinition fore_right = body.addOrReplaceChild("fore_right", CubeListBuilder.create().texOffs(33, 23).addBox(-2.5F, -3.0F, -2.5F, 5.0F, 6.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offset(-4.0F, 0.0F, -5.0F));

        PartDefinition elbow_right = fore_right.addOrReplaceChild("elbow_right", CubeListBuilder.create().texOffs(35, 38).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 7.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 3.0F, 0.0F));

        PartDefinition forepaw_right = elbow_right.addOrReplaceChild("forepaw_right", CubeListBuilder.create().texOffs(0, 49).addBox(-2.0F, -0.5F, -3.0F, 4.0F, 2.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 5.5F, 0.0F));

        PartDefinition rear_right = body.addOrReplaceChild("rear_right", CubeListBuilder.create().texOffs(56, 23).addBox(-2.0F, -2.0F, -2.5F, 4.0F, 7.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offset(-3.0F, 0.0F, 7.0F));

        PartDefinition hock_right = rear_right.addOrReplaceChild("hock_right", CubeListBuilder.create().texOffs(69, 38).addBox(-1.5F, -0.5F, -1.25F, 3.0F, 5.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 4.5F, 0.5F));

        PartDefinition hindpaw_right = hock_right.addOrReplaceChild("hindpaw_right", CubeListBuilder.create().texOffs(0, 49).addBox(-2.0F, -0.5F, -2.5F, 4.0F, 2.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 4.0F, 0.0F));

        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(84, 0).addBox(-1.5F, -2.0F, -1.0F, 3.0F, 4.0F, 12.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -1.0F, 9.0F, 0.5236F, 0.0F, 0.0F));

        PartDefinition leash = body.addOrReplaceChild("leash", CubeListBuilder.create().texOffs(104, 23).addBox(-0.15F, 0.0F, -1.5F, 0.0F, 4.0F, 3.0F, new CubeDeformation(0.0F))
        .texOffs(82, 38).addBox(-1.65F, 0.0F, 0.0F, 3.0F, 4.0F, 0.0F, new CubeDeformation(0.0F))
        .texOffs(34, 49).addBox(-0.25F, -1.0F, -1.0F, 1.0F, 2.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(6.3F, 0.0F, -8.4F, 0.0F, 0.0F, -0.192F));

        PartDefinition loose_links = leash.addOrReplaceChild("loose_links", CubeListBuilder.create().texOffs(104, 27).addBox(-0.15F, 0.0F, -1.5F, 0.0F, 4.0F, 3.0F, new CubeDeformation(0.0F))
        .texOffs(82, 42).addBox(-1.65F, 0.0F, 0.0F, 3.0F, 4.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 4.0F, 0.0F));

        return LayerDefinition.create(meshdefinition, 128, 128);
    }
}
