package com.auranite.keepersofthestonesthree.elements.ether.state;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EtherStoneStateTest {
    @Test
    void activationGrantsOneHundredWithoutRefillingOnEveryTick() {
        EtherStoneState state = new EtherStoneState(false, 0);
        assertTrue(state.setStoneActive(true));
        assertEquals(100, state.getEnergy());
        assertFalse(state.triggerStrike());
        assertTrue(state.armStrike());
        assertTrue(state.triggerStrike());
        assertFalse(state.setStoneActive(true));
        assertEquals(0, state.getEnergy());
    }

    @Test
    void preparationRequiresOneHundredAndAConfirmedStrikeClearsTheEntireReserve() {
        EtherStoneState state = new EtherStoneState(true, 99);
        assertFalse(state.armStrike());
        assertFalse(state.triggerStrike());
        state.restoreEnergy(1);
        assertTrue(state.armStrike());
        assertEquals(100, state.getEnergy());
        assertTrue(state.triggerStrike());
        assertEquals(0, state.getEnergy());
        assertFalse(state.isStrikeArmed());
        assertFalse(state.triggerStrike());
        state.restoreEnergy(120);
        assertTrue(state.armStrike());
        assertTrue(state.triggerStrike());
        assertEquals(0, state.getEnergy());
    }

    @Test
    void cancellingPreparationPreservesEnergyAndCannotRefundAnAlreadyConsumedStrike() {
        EtherStoneState state = new EtherStoneState(true, 100);
        assertTrue(state.armStrike());
        assertFalse(state.armStrike());
        assertTrue(state.cancelStrike());
        assertEquals(100, state.getEnergy());
        assertFalse(state.cancelStrike());
        assertFalse(state.triggerStrike());
        assertTrue(state.armStrike());
        assertTrue(state.triggerStrike());
        assertFalse(state.cancelStrike());
        assertEquals(0, state.getEnergy());
        state.restoreEnergy(EtherStoneState.RESONANCE_ENERGY);
        state.restoreEnergy(EtherStoneState.HIT_ENERGY);
        assertEquals(60, state.getEnergy());
        assertFalse(state.armStrike());
    }

    @Test
    void energyCapsAtOneHundredTwentyWithoutOverflow() {
        EtherStoneState state = new EtherStoneState(true, 110);
        assertTrue(state.restoreEnergy(Integer.MAX_VALUE));
        assertEquals(120, state.getEnergy());
        assertFalse(state.restoreEnergy(50));
        assertFalse(state.restoreEnergy(-100));
        assertEquals(120, state.getEnergy());
    }

    @Test
    void deactivationClearsEnergyAndRestoringSavedStateDoesNotReactivateIt() {
        EtherStoneState state = new EtherStoneState(true, 75);
        assertFalse(state.setStoneActive(true));
        assertEquals(75, state.getEnergy());
        state.setStoneActive(false);
        assertEquals(0, state.getEnergy());
        assertFalse(state.armStrike());
        assertFalse(state.restoreEnergy(100));
        state.setStoneActive(true);
        assertEquals(100, state.getEnergy());
        assertFalse(state.isStrikeArmed());
        assertEquals(0, new EtherStoneState(false, 120).getEnergy());
        assertEquals(0, new EtherStoneState(true, Integer.MIN_VALUE).getEnergy());
        assertEquals(120, new EtherStoneState(true, Integer.MAX_VALUE).getEnergy());
    }

    @Test
    void preparationRestoresOnlyWithAnActiveStoneAndEnoughEnergyAndClearsOnDeactivation() {
        EtherStoneState state = new EtherStoneState(true, 120, true);
        assertTrue(state.isStrikeArmed());
        assertFalse(state.setStoneActive(true));
        assertTrue(state.isStrikeArmed());
        state.setStoneActive(false);
        assertFalse(state.isStrikeArmed());
        state.setStoneActive(true);
        assertFalse(state.isStrikeArmed());
        assertFalse(new EtherStoneState(false, 120, true).isStrikeArmed());
        assertFalse(new EtherStoneState(true, 99, true).isStrikeArmed());
        assertFalse(new EtherStoneState(true, 100).isStrikeArmed());
    }
}
