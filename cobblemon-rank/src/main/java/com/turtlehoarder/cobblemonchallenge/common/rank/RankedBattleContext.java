/*
 * Decompiled with CFR 0.152.
 */
package com.turtlehoarder.cobblemonchallenge.common.rank;

import com.turtlehoarder.cobblemonchallenge.common.rank.BattleQueueType;
import com.turtlehoarder.cobblemonchallenge.common.rank.CombatRank;
import com.turtlehoarder.cobblemonchallenge.common.rank.RankedOpponentType;
import java.util.UUID;

public record RankedBattleContext(UUID battleId, UUID challengerId, UUID challengedId, BattleQueueType queueType, String formatName, long startedAtMillis, RankedOpponentType opponentType, String botName, CombatRank botRank, int botElo, double botWinMultiplier, double botLossMultiplier) {
    public RankedBattleContext(UUID battleId, UUID challengerId, UUID challengedId, BattleQueueType queueType, String formatName, long startedAtMillis) {
        this(battleId, challengerId, challengedId, queueType, formatName, startedAtMillis, RankedOpponentType.PLAYER, "", null, 0, 1.0, 1.0);
    }

    public boolean isRanked() {
        return this.queueType.isRanked();
    }

    public boolean isBotBattle() {
        return this.opponentType == RankedOpponentType.BOT;
    }
}
