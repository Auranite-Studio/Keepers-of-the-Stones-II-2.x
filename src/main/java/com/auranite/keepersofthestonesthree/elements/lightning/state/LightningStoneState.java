package com.auranite.keepersofthestonesthree.elements.lightning.state;

public final class LightningStoneState {
    public static final int MAX_CHARGE = 100;
    public static final float DAMAGE_MULTIPLIER = 2.0F;
    private boolean stoneActive;
    private int charge;

    public LightningStoneState(boolean stoneActive, int charge) {
        this.stoneActive = stoneActive;
        this.charge = stoneActive ? Math.clamp(charge, 0, MAX_CHARGE) : 0;
    }

    public boolean isStoneActive() { return stoneActive; }
    public int getCharge() { return charge; }

    public boolean setStoneActive(boolean active) {
        if (active == stoneActive) return false;
        stoneActive = active;
        charge = 0;
        return true;
    }

    public boolean recordDoubleCritical() { return addCharge(5); }
    public boolean recordElectricResonance() { return addCharge(35); }

    private boolean addCharge(int amount) {
        if (!stoneActive || charge == MAX_CHARGE) return false;
        charge = Math.min(MAX_CHARGE, charge + amount);
        return true;
    }

    public boolean spendCharge() {
        if (!stoneActive || charge < MAX_CHARGE) return false;
        charge = 0;
        return true;
    }
}
