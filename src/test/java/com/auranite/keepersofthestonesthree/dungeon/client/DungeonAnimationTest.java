package com.auranite.keepersofthestonesthree.dungeon.client;

import com.auranite.keepersofthestonesthree.dungeon.client.model.*;
import com.auranite.keepersofthestonesthree.dungeon.client.model.animations.*;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

class DungeonAnimationTest {
    @Test
    void animationChannelsResolveAgainstBakedModels() throws ReflectiveOperationException {
        verify(CursedKeeperModel.createBodyLayer(), CursedKeeperAnimations.class);
        verify(EnergiumGolemModel.createBodyLayer(), EnergiumGolemAnimations.class);
        verify(CursedKnightModel.createBodyLayer(), CursedKnightAnimations.class);
        verify(CursedSquireModel.createBodyLayer(), CursedSquireAnimations.class);
    }

    private static void verify(LayerDefinition layer, Class<?> clips) throws ReflectiveOperationException {
        var root = layer.bakeRoot();
        for (var field : clips.getFields()) {
            if (field.getType() != AnimationDefinition.class) continue;
            var clip = (AnimationDefinition) field.get(null);
            assertTrue(clip.lengthInSeconds() > 0 && !clip.boneAnimations().isEmpty(), field.toString());
            for (String bone : clip.boneAnimations().keySet()) {
                assertTrue(bone.equals("root") || root.getAllParts().anyMatch(part -> part.hasChild(bone)),
                        () -> field + " references missing bone " + bone);
            }
        }
    }
}
