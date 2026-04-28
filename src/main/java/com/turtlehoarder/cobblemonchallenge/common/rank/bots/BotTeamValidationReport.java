package com.turtlehoarder.cobblemonchallenge.common.rank.bots;

import com.turtlehoarder.cobblemonchallenge.common.rank.CombatRank;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public class BotTeamValidationReport {
    private final List<Entry> entries = new ArrayList<>();
    private final Map<CombatRank, Integer> validByRank = new EnumMap<>(CombatRank.class);
    private final Map<CombatRank, Integer> invalidByRank = new EnumMap<>(CombatRank.class);

    public void addValid(Path path, BotTeam team) {
        CombatRank rank = team == null || team.getRank() == null ? CombatRank.BRONZE : team.getRank();
        this.validByRank.merge(rank, 1, Integer::sum);
        this.entries.add(new Entry(path, team == null ? null : team.getId(), rank, true, List.of()));
    }

    public void addInvalid(Path path, BotTeam team, List<String> errors) {
        CombatRank rank = team == null || team.getRank() == null ? null : team.getRank();
        if (rank != null) {
            this.invalidByRank.merge(rank, 1, Integer::sum);
        }
        this.entries.add(new Entry(path, team == null ? null : team.getId(), rank, false, errors == null ? List.of("Unknown validation error") : List.copyOf(errors)));
    }

    public int getValidCount() {
        return this.validByRank.values().stream().mapToInt(Integer::intValue).sum();
    }

    public int getInvalidCount() {
        return (int)this.entries.stream().filter(entry -> !entry.valid()).count();
    }

    public int getValidCount(CombatRank rank) {
        return this.validByRank.getOrDefault(rank, 0);
    }

    public int getInvalidCount(CombatRank rank) {
        return this.invalidByRank.getOrDefault(rank, 0);
    }

    public List<Entry> getEntries() {
        return List.copyOf(this.entries);
    }

    public List<Entry> getInvalidEntries() {
        return this.entries.stream().filter(entry -> !entry.valid()).toList();
    }

    public record Entry(Path path, String teamId, CombatRank rank, boolean valid, List<String> messages) {
    }
}
