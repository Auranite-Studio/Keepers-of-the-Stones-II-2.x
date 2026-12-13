package com.auranite.keepersofthestonesthree.elements.ether.state;

public final class EtherStoneState {
    public static final int INITIAL_ENERGY = 100;
    public static final int MAX_ENERGY = 120;
    public static final int STRIKE_COST = 100;
    public static final int HIT_ENERGY = 10;
    public static final int RESONANCE_ENERGY = 50;

    private boolean stoneActive;
    private int energy;
    private boolean strikeArmed;

    public EtherStoneState(boolean stoneActive, int energy) {
        this(stoneActive, energy, false);
    }

    public EtherStoneState(boolean stoneActive, int energy, boolean strikeArmed) {
        this.stoneActive = stoneActive;
        this.energy = stoneActive ? Math.clamp(energy, 0, MAX_ENERGY) : 0;
        this.strikeArmed = stoneActive && this.energy >= STRIKE_COST && strikeArmed;
    }

    public boolean setStoneActive(boolean active) {
        if (stoneActive == active) return false;
        stoneActive = active;
        energy = active ? INITIAL_ENERGY : 0;
        strikeArmed = false;
        return true;
    }

    public boolean restoreEnergy(int amount) {
        if (!stoneActive || amount <= 0 || energy == MAX_ENERGY) return false;
        energy = (int) Math.min(MAX_ENERGY, (long) energy + amount);
        return true;
    }

    public boolean armStrike() {
        if (!stoneActive || strikeArmed || energy < STRIKE_COST) return false;
        strikeArmed = true;
        return true;
    }

    public boolean cancelStrike() {
        if (!strikeArmed) return false;
        strikeArmed = false;
        return true;
    }

    public boolean triggerStrike() {
        if (!stoneActive || !strikeArmed || energy < STRIKE_COST) return false;
        energy = 0;
        strikeArmed = false;
        return true;
    }

    public boolean isStoneActive() {
        return stoneActive;
    }

    public int getEnergy() {
        return energy;
    }

    public boolean isStrikeArmed() {
        return strikeArmed;
    }
}
