package com.auranite.keepersofthestonesthree.elements.ice.state;

/** Server-owned points and transient beam timing, independent of Minecraft. */
public final class IceStoneState {
    public static final int MAX_FREEZE_POINTS = 3;
    public static final int ABILITY_DURATION = 60;
    public static final int DAMAGE_INTERVAL = 20;
    public static final float DAMAGE_MULTIPLIER = 1.1F;

    private boolean stoneActive;
    private int freezePoints;
    private int abilityTicksRemaining;

    public IceStoneState(boolean stoneActive, int freezePoints) {
        this.stoneActive = stoneActive;
        this.freezePoints = stoneActive ? Math.clamp(freezePoints, 0, MAX_FREEZE_POINTS) : 0;
    }

    public boolean setStoneActive(boolean active) {
        if (stoneActive == active) return false;
        stoneActive = active;
        freezePoints = 0;
        cancelAbility();
        return true;
    }

    public boolean recordIceResonance() {
        return addFreezePoints(2);
    }

    public boolean recordFrozenHit() {
        return addFreezePoints(1);
    }

    private boolean addFreezePoints(int amount) {
        if (!stoneActive || freezePoints == MAX_FREEZE_POINTS) return false;
        freezePoints = Math.min(MAX_FREEZE_POINTS, freezePoints + amount);
        return true;
    }

    public boolean startFrostBeam() {
        if (!stoneActive || isAbilityActive() || freezePoints < MAX_FREEZE_POINTS) return false;
        freezePoints = 0;
        abilityTicksRemaining = ABILITY_DURATION;
        return true;
    }

    /** Includes the final pulse before the cast expires. */
    public boolean tickAbility() {
        if (!isAbilityActive()) return false;
        abilityTicksRemaining--;
        return abilityTicksRemaining % DAMAGE_INTERVAL == 0;
    }

    public void cancelAbility() { abilityTicksRemaining = 0; }
    public boolean isStoneActive() { return stoneActive; }
    public int getFreezePoints() { return freezePoints; }
    public boolean isAbilityActive() { return abilityTicksRemaining > 0; }
}
