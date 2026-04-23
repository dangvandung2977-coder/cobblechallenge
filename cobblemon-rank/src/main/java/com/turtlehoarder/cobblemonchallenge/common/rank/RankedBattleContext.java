/*
 * Decompiled with CFR 0.152.
 */
package com.turtlehoarder.cobblemonchallenge.common.rank;

import com.turtlehoarder.cobblemonchallenge.common.rank.BattleQueueType;
import java.util.UUID;

public record RankedBattleContext(UUID battleId, UUID challengerId, UUID challengedId, BattleQueueType queueType, String formatName, long startedAtMillis) {
    public boolean isRanked() {
        return this.queueType.isRanked();
    }
}

