package com.auranite.keepersofthestonesthree.dungeon.entity;

import org.junit.jupiter.api.Test;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class KeeperWavesTest {
    @Test
    void eachCastHasItsOwnReinforcementsBeforeLanding() {
        var waves = new ArrayList<StringBuilder>();
        for (int tick = 1; tick <= 2196; tick++) {
            switch (KeeperWaves.at(tick)) {
                case CAST -> waves.add(new StringBuilder());
                case KNIGHT -> waves.getLast().append('K');
                case SQUIRE -> waves.getLast().append('S');
                case LAND -> assertEquals(2196, tick);
            }
        }
        assertEquals(List.of("K", "KS", "KSKS"), waves.stream().map(StringBuilder::toString).toList());
        assertEquals(KeeperWaves.LAND, KeeperWaves.at(2196));
    }
}
