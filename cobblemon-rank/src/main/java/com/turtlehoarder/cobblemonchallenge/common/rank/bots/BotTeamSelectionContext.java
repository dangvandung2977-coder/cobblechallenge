package com.turtlehoarder.cobblemonchallenge.common.rank.bots;

import com.turtlehoarder.cobblemonchallenge.common.rank.CombatRank;
import java.util.List;

public record BotTeamSelectionContext(
    CombatRank requestedRank,
    String battleFormat,
    String difficultyMode,
    boolean competitiveOnly,
    int minimumEstimatedStrength,
    List<String> recentTeamIdsToAvoid
) {
    public List<String> recentTeamIdsToAvoid() {
        return this.recentTeamIdsToAvoid == null ? List.of() : this.recentTeamIdsToAvoid;
    }
}
