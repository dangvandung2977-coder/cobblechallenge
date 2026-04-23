/*
 * Decompiled with CFR 0.152.
 */
package com.turtlehoarder.cobblemonchallenge.common.rank;

public enum BattleQueueType {
    RANKED("Ranked"),
    UNRANKED("Unranked");

    private final String displayName;

    private BattleQueueType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return this.displayName;
    }

    public boolean isRanked() {
        return this == RANKED;
    }
}

