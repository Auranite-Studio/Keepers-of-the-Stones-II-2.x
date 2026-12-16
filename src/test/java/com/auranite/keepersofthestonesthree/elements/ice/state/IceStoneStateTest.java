package com.auranite.keepersofthestonesthree.elements.ice.state;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class IceStoneStateTest {
    @Test
    void activationStartsEmptyAndRewardsCapAtThree() {
        IceStoneState state = new IceStoneState(false, 3);
        assertFalse(state.recordIceResonance());
        assertTrue(state.setStoneActive(true));
        assertEquals(0, state.getFreezePoints());
        assertTrue(state.recordIceResonance());
        assertEquals(2, state.getFreezePoints());
        assertTrue(state.recordFrozenHit());
        assertFalse(state.recordIceResonance());
        assertEquals(3, state.getFreezePoints());
        assertFalse(state.setStoneActive(true));
        assertEquals(3, state.getFreezePoints());
    }

    @Test
    void resonanceClampsAndFrozenHitsRequireActiveStone() {
        IceStoneState state = new IceStoneState(false, 0);
        assertFalse(state.recordFrozenHit());
        state.setStoneActive(true);
        assertTrue(state.recordFrozenHit());
        assertEquals(1, state.getFreezePoints());
        assertTrue(state.recordIceResonance());
        assertEquals(3, state.getFreezePoints());
        assertFalse(state.recordFrozenHit());
        assertEquals(3, state.getFreezePoints());
        assertTrue(new IceStoneState(true, 2).recordIceResonance());
    }

    @Test
    void beamRequiresFullReserveAndCannotRestartDuringCast() {
        IceStoneState state = new IceStoneState(true, 2);
        assertFalse(state.startFrostBeam());
        state.recordIceResonance();
        assertTrue(state.startFrostBeam());
        assertEquals(0, state.getFreezePoints());
        for (int i = 0; i < 3; i++) state.recordIceResonance();
        assertFalse(state.startFrostBeam());
        assertEquals(3, state.getFreezePoints());
    }

    @Test
    void exactlyThreePulsesIncludeTheFinalTick() {
        IceStoneState state = new IceStoneState(true, 3);
        state.startFrostBeam();
        List<Integer> pulses = new ArrayList<>();
        for (int tick = 1; tick <= 80; tick++) if (state.tickAbility()) pulses.add(tick);
        assertEquals(List.of(20, 40, 60), pulses);
        assertFalse(state.isAbilityActive());
    }

    @Test
    void cancellingDoesNotRefundAndDeactivationClearsEverything() {
        IceStoneState state = new IceStoneState(true, 3);
        state.startFrostBeam();
        state.cancelAbility();
        assertFalse(state.tickAbility());
        assertEquals(0, state.getFreezePoints());
        state.recordIceResonance();
        state.setStoneActive(false);
        assertEquals(0, state.getFreezePoints());
        assertFalse(state.startFrostBeam());
        state.setStoneActive(true);
        assertEquals(0, state.getFreezePoints());
    }

    @Test
    void restoredValuesAreClampedAndCastIsTransient() {
        assertEquals(0, new IceStoneState(true, -1).getFreezePoints());
        assertEquals(3, new IceStoneState(true, Integer.MAX_VALUE).getFreezePoints());
        assertEquals(0, new IceStoneState(false, 3).getFreezePoints());
        assertFalse(new IceStoneState(true, 3).isAbilityActive());
    }
}
