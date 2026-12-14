package com.auranite.keepersofthestonesthree.dungeon.entity;

/** Absolute ticks from the start of the encounter, including the original nested summon delays. */
enum KeeperWaves {
    AWAKEN, HOVER, CAST, KNIGHT, SQUIRE, FALL, LAND, NONE;

    static KeeperWaves at(int tick) {
        return switch (tick) {
            case 15 -> AWAKEN;
            case 82, 206, 873, 1540 -> HOVER;
            case 139, 806, 1473 -> CAST;
            case 177, 834, 1491, 1557 -> KNIGHT;
            case 882, 1519, 1605 -> SQUIRE;
            case 2140 -> FALL;
            case 2196 -> LAND;
            default -> NONE;
        };
    }
}
