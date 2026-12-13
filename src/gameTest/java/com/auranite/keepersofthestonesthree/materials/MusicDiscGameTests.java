package com.auranite.keepersofthestonesthree.materials;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

@GameTestHolder("kots")
@PrefixGameTestTemplate(false)
public class MusicDiscGameTests {
    @GameTest(template = "empty")
    public static void jukeboxPlaysEachRecord(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 2, 2);
        helper.setBlock(pos, Blocks.JUKEBOX);
        var jukebox = (JukeboxBlockEntity) helper.getBlockEntity(pos);
        var player = jukebox.getSongPlayer();
        for (String song : List.of("ancient_mood", "hope", "call_of_the_past")) {
            var disc = new ItemStack(MaterialItem.item("music_disc_" + song));
            helper.assertTrue(jukebox.canPlaceItem(0, disc), "Rejected " + song);
            jukebox.setTheItem(disc);
            helper.assertTrue(player.isPlaying(), "Did not start " + song);
            var sound = player.getSong().soundEvent().value().getLocation();
            helper.assertTrue(sound.toString().equals("kots:record." + song), "Unexpected sound " + sound);
            jukebox.splitTheItem(1);
            helper.assertTrue(!player.isPlaying(), "Did not stop " + song);
        }
        helper.succeed();
    }
}
