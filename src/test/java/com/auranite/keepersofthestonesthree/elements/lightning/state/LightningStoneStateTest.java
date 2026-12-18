package com.auranite.keepersofthestonesthree.elements.lightning.state;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LightningStoneStateTest {
    @Test
    void rewardsCapAndSpendOnlyAtFullCharge() {
        var state = new LightningStoneState(false, 100);
        assertFalse(state.recordDoubleCritical());
        assertTrue(state.setStoneActive(true));
        assertTrue(state.recordDoubleCritical());
        assertEquals(5, state.getCharge());
        assertTrue(state.recordElectricResonance());
        assertEquals(40, state.getCharge());
        assertFalse(state.spendCharge());
        state.recordElectricResonance();
        state.recordElectricResonance();
        assertEquals(100, state.getCharge());
        assertFalse(state.recordDoubleCritical());
        assertTrue(state.spendCharge());
        assertEquals(0, state.getCharge());
        assertFalse(state.spendCharge());
    }

    @Test
    void restorationAndDeactivation() {
        var state = new LightningStoneState(true, 75);
        assertFalse(state.setStoneActive(true));
        assertEquals(75, state.getCharge());
        assertTrue(state.setStoneActive(false));
        assertEquals(0, state.getCharge());
        assertEquals(100, new LightningStoneState(true, Integer.MAX_VALUE).getCharge());
        assertEquals(0, new LightningStoneState(true, -10).getCharge());
    }
}
