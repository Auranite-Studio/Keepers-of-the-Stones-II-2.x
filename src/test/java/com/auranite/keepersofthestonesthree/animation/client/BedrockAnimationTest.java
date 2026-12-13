package com.auranite.keepersofthestonesthree.animation.client;

import com.auranite.keepersofthestonesthree.animation.client.BedrockAnimation.PlayerAnimation;
import com.auranite.keepersofthestonesthree.animation.client.BedrockAnimation.PlayerBone;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class BedrockAnimationTest {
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
