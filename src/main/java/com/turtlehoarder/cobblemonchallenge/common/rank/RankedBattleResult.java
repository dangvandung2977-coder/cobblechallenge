/*
 * Decompiled with CFR 0.152.
 */
package com.turtlehoarder.cobblemonchallenge.common.rank;

import com.turtlehoarder.cobblemonchallenge.common.rank.CombatRank;

public record RankedBattleResult(String ladder, int eloDelta, int oldElo, int newElo, CombatRank oldRank, CombatRank newRank, long rewardedMoney, int rewardedItems, boolean counted, String reason) {
    public boolean rankChanged() {
        return this.oldRank != this.newRank;
    }
}

