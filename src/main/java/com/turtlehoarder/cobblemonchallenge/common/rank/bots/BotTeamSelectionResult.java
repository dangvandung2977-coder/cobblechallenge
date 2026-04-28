package com.turtlehoarder.cobblemonchallenge.common.rank.bots;

public record BotTeamSelectionResult(
    boolean success,
    BotTeam team,
    String reason,
    int candidateCount
) {
    public static BotTeamSelectionResult success(BotTeam team, String reason, int candidateCount) {
        return new BotTeamSelectionResult(true, team, reason, candidateCount);
    }

    public static BotTeamSelectionResult failure(String reason) {
        return new BotTeamSelectionResult(false, null, reason, 0);
    }
}
