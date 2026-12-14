package com.auranite.keepersofthestonesthree.dungeon.client.model;

import net.minecraft.client.model.geom.*;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.resources.ResourceLocation;

// Blockbench export from docs/cursed-mobs/dusk/dusk_bell.bbmodel
public final class DuskBellModel {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ResourceLocation.parse("kots:wandering_bell"), "main");

    public static LayerDefinition createBodyLayer() {
        MeshDefinition meshdefinition = new MeshDefinition();
        PartDefinition partdefinition = meshdefinition.getRoot();

        PartDefinition root = partdefinition.addOrReplaceChild("root", CubeListBuilder.create(), PartPose.offset(0.0F, 24.0F, 0.0F));

        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-7.5F, 6.2F, -6.5F, 15.0F, 9.0F, 13.0F, new CubeDeformation(0.0F))
        .texOffs(0, 23).addBox(-9.5F, 15.0F, -8.5F, 19.0F, 4.0F, 17.0F, new CubeDeformation(0.0F))
        .texOffs(0, 45).addBox(-8.0F, 6.0F, -7.0F, 16.0F, 4.0F, 14.0F, new CubeDeformation(0.0F))
        .texOffs(72, 45).addBox(-6.5F, 3.0F, -5.5F, 13.0F, 3.0F, 11.0F, new CubeDeformation(0.0F))
        .texOffs(37, 64).addBox(-6.0F, -2.0F, -1.5F, 12.0F, 2.0F, 3.0F, new CubeDeformation(0.0F))
        .texOffs(68, 64).addBox(3.0F, 0.0F, -1.0F, 2.0F, 3.0F, 2.0F, new CubeDeformation(0.0F))
        .texOffs(68, 64).addBox(-5.0F, 0.0F, -1.0F, 2.0F, 3.0F, 2.0F, new CubeDeformation(0.0F))
        .texOffs(77, 64).addBox(-2.0F, 6.0F, -8.0F, 4.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -24.0F, 0.0F));

        PartDefinition shackle_left = body.addOrReplaceChild("shackle_left", CubeListBuilder.create().texOffs(121, 48).addBox(0.0F, -4.0F, -1.5F, 0.0F, 4.0F, 3.0F, new CubeDeformation(0.0F))
        .texOffs(21, 67).addBox(-1.5F, -4.0F, 0.0F, 3.0F, 4.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(5.0F, -1.0F, 0.0F, 0.0F, 0.0F, 0.2793F));

        PartDefinition link_left = shackle_left.addOrReplaceChild("link_left", CubeListBuilder.create().texOffs(121, 45).addBox(0.0F, -3.0F, -1.5F, 0.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
        .texOffs(21, 64).addBox(-1.5F, -3.0F, 0.0F, 3.0F, 3.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -4.0F, 0.0F));

        PartDefinition rag_left = body.addOrReplaceChild("rag_left", CubeListBuilder.create().texOffs(61, 45).addBox(0.7F, -1.75F, -2.5F, 0.0F, 5.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(8.0F, 8.0F, 0.0F, 0.0F, 0.0F, -0.1571F));

        PartDefinition fringe_left = rag_left.addOrReplaceChild("fringe_left", CubeListBuilder.create().texOffs(61, 50).addBox(0.7F, 0.0F, -2.5F, 0.0F, 5.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 3.25F, 0.0F));

        PartDefinition shackle_right = body.addOrReplaceChild("shackle_right", CubeListBuilder.create().texOffs(121, 48).addBox(0.0F, -4.0F, -1.5F, 0.0F, 4.0F, 3.0F, new CubeDeformation(0.0F))
        .texOffs(21, 67).addBox(-1.5F, -4.0F, 0.0F, 3.0F, 4.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-5.0F, -1.0F, 0.0F, 0.0F, 0.0F, -0.2793F));

        PartDefinition link_right = shackle_right.addOrReplaceChild("link_right", CubeListBuilder.create().texOffs(121, 45).addBox(0.0F, -3.0F, -1.5F, 0.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
        .texOffs(21, 64).addBox(-1.5F, -3.0F, 0.0F, 3.0F, 3.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -4.0F, 0.0F));

        PartDefinition rag_right = body.addOrReplaceChild("rag_right", CubeListBuilder.create().texOffs(61, 45).addBox(-0.7F, -1.75F, -2.5F, 0.0F, 5.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-8.0F, 8.0F, 0.0F, 0.0F, 0.0F, 0.1571F));

        PartDefinition fringe_right = rag_right.addOrReplaceChild("fringe_right", CubeListBuilder.create().texOffs(61, 50).addBox(-0.7F, 0.0F, -2.5F, 0.0F, 5.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 3.25F, 0.0F));

        PartDefinition tongue = body.addOrReplaceChild("tongue", CubeListBuilder.create().texOffs(28, 64).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 4.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 18.0F, 0.0F));

        PartDefinition clapper = tongue.addOrReplaceChild("clapper", CubeListBuilder.create().texOffs(0, 64).addBox(-2.5F, 0.0F, -2.5F, 5.0F, 4.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 2.0F, 0.0F));

        return LayerDefinition.create(meshdefinition, 128, 128);
    }
}
