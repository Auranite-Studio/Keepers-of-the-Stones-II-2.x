package com.auranite.keepersofthestonesthree.animation.client;

import com.auranite.keepersofthestonesthree.animation.AbilityAnimation;
import com.auranite.keepersofthestonesthree.animation.client.BedrockAnimation.PlayerAnimation;
import com.auranite.keepersofthestonesthree.elements.fire.state.FireStoneState;
import com.auranite.keepersofthestonesthree.animation.client.BedrockAnimation.PlayerBone;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BedrockAnimationTest {
    @Test
    void everyAbilityHasAFiniteGestureAndFlameMatchesItsServerDuration() throws IOException {
        try (var stream = getClass().getResourceAsStream("/assets/kots/bedrock_animations/abilities.json")) {
            assertNotNull(stream);
            var file = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
            var clips = file.getAsJsonObject("animations");
            for (var ability : AbilityAnimation.values()) {
                var entry = clips.getAsJsonObject(ability.id.substring("kots:".length()));
                assertNotNull(entry, ability.id);
                var clip = new PlayerAnimation(entry);
                assertTrue(clip.length > 0 && Float.isFinite(clip.length) && !clip.loop && !clip.holdOnLastFrame, ability.id);
                assertTrue(clip.bones.get("right_arm").rotations.size() > 1, ability.id);
                if (ability == AbilityAnimation.FLAME_TONGUE) {
                    assertEquals(FireStoneState.ABILITY_DURATION, clip.length * 20);
                }
            }
        }
    }

    @Test
    void samplesBothStoneAnimations() throws IOException {
        for (String name : new String[]{"transformation", "detransformation"}) {
            String key = "animation.player." + name;
            try (var stream = getClass().getResourceAsStream("/assets/kots/bedrock_animations/" + key + ".json")) {
                assertNotNull(stream);
                var file = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
                var clip = new PlayerAnimation(file.getAsJsonObject("animations").getAsJsonObject(key));
                assertEquals(2f, clip.length);
                var head = clip.bones.get("head").rotations;
                assertEquals(name.equals("transformation") ? -12.5 : 21.25, PlayerBone.interpolate(head, 0.25f, null).x);
                assertEquals(0, PlayerBone.interpolate(head, clip.length, null).x);
            }
        }
    }

    @Test
    void sortsFramesAndSwitchesFromPreToPostAtTheKey() {
        var bone = new PlayerBone(JsonParser.parseString("""
                {"position":{"1.0":{"pre":[4,0,0],"post":[8,0,0]},"0.0":[0,0,0]}}
                """).getAsJsonObject());
        assertEquals(2, PlayerBone.interpolate(bone.positions, 0.5f, null).x);
        assertEquals(8, PlayerBone.interpolate(bone.positions, 1f, null).x);
    }
}
