/*
 * Decompiled with CFR 0.152.
 */
package com.turtlehoarder.cobblemonchallenge.common.rank;

import com.turtlehoarder.cobblemonchallenge.common.rank.CombatRank;
import com.turtlehoarder.cobblemonchallenge.common.rank.SeasonStats;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class CombatRankPlayerData {
    private String uuid;
    private int elo;
    private String currentRank;
    private int wins;
    private int losses;
    private String highestRank;
    private int soloElo;
    private int duoElo;
    private int soloWins;
    private int soloLosses;
    private int duoWins;
    private int duoLosses;
    private String soloCurrentRank;
    private String duoCurrentRank;
    private String soloHighestRank;
    private String duoHighestRank;
    private Map<String, SeasonStats> seasonStats = new HashMap<String, SeasonStats>();
    private Set<String> claimedRankRewards = new HashSet<String>();
    private Map<String, Integer> botDailyWins = new HashMap<String, Integer>();

    public CombatRankPlayerData() {
    }

    public CombatRankPlayerData(String uuid, int startingElo, CombatRank startingRank) {
        this.uuid = uuid;
        this.soloElo = this.clampElo(startingElo);
        this.duoElo = this.clampElo(startingElo);
        this.soloCurrentRank = startingRank.name();
        this.duoCurrentRank = startingRank.name();
        this.soloHighestRank = startingRank.name();
        this.duoHighestRank = startingRank.name();
        this.syncLegacyFields();
    }

    public String getUuid() {
        return this.uuid;
    }

    public void setUuid(String uuid) {
        this.uuid = uuid;
    }

    public int getElo() {
        this.syncLegacyFields();
        return this.elo;
    }

    public void setElo(int elo) {
        int clamped;
        this.soloElo = clamped = this.clampElo(elo);
        this.duoElo = clamped;
        this.syncLegacyFields();
    }

    public CombatRank getCurrentRankEnum() {
        this.syncLegacyFields();
        return CombatRank.fromString(this.currentRank);
    }

    public void setCurrentRank(CombatRank currentRank) {
        String name;
        this.currentRank = name = currentRank.name();
        this.soloCurrentRank = name;
        this.duoCurrentRank = name;
        this.syncLegacyFields();
    }

    public int getWins() {
        this.syncLegacyFields();
        return this.wins;
    }

    public void incrementWins() {
        ++this.soloWins;
        this.syncLegacyFields();
    }

    public int getLosses() {
        this.syncLegacyFields();
        return this.losses;
    }

    public void incrementLosses() {
        ++this.soloLosses;
        this.syncLegacyFields();
    }

    public CombatRank getHighestRankEnum() {
        this.syncLegacyFields();
        return CombatRank.fromString(this.highestRank);
    }

    public void setHighestRank(CombatRank highestRank) {
        String name;
        this.highestRank = name = highestRank.name();
        this.soloHighestRank = name;
        this.duoHighestRank = name;
        this.syncLegacyFields();
    }

    public Map<String, SeasonStats> getSeasonStats() {
        if (this.seasonStats == null) {
            this.seasonStats = new HashMap<String, SeasonStats>();
        }
        return this.seasonStats;
    }

    public SeasonStats getSeasonStats(String seasonId) {
        return this.getSeasonStats().computeIfAbsent(seasonId, ignored -> new SeasonStats());
    }

    public Set<String> getClaimedRankRewards() {
        if (this.claimedRankRewards == null) {
            this.claimedRankRewards = new HashSet<String>();
        }
        return this.claimedRankRewards;
    }

    public Map<String, Integer> getBotDailyWins() {
        if (this.botDailyWins == null) {
            this.botDailyWins = new HashMap<String, Integer>();
        }
        return this.botDailyWins;
    }

    public int getBotDailyWins(String key) {
        if (key == null || key.isBlank()) {
            return 0;
        }
        return Math.max(0, this.getBotDailyWins().getOrDefault(key, 0));
    }

    public void incrementBotDailyWins(String key) {
        if (key == null || key.isBlank()) {
            return;
        }
        this.getBotDailyWins().put(key, this.getBotDailyWins(key) + 1);
    }

    public void pruneBotDailyWins(String activeDayPrefix) {
        if (activeDayPrefix == null || activeDayPrefix.isBlank()) {
            return;
        }
        this.getBotDailyWins().keySet().removeIf(key -> key == null || !key.startsWith(activeDayPrefix));
    }

    public boolean hasClaimedReward(CombatRank rank) {
        return this.getClaimedRankRewards().contains(rank.name());
    }

    public void markRewardClaimed(CombatRank rank) {
        this.getClaimedRankRewards().add(rank.name());
    }

    public void normalizeClaimedRewards() {
        HashSet<String> normalized = new HashSet<String>();
        block0: for (String rawRank : this.getClaimedRankRewards()) {
            if (rawRank == null || rawRank.isBlank()) continue;
            for (CombatRank rank : CombatRank.values()) {
                if (!rank.name().equalsIgnoreCase(rawRank.trim())) continue;
                normalized.add(rank.name());
                continue block0;
            }
        }
        this.claimedRankRewards = normalized;
    }

    public void initializeModes(int defaultElo, CombatRank defaultRank) {
        CombatRank fallbackHighest;
        int legacyFallback;
        int n = legacyFallback = this.elo > 0 ? this.elo : defaultElo;
        if (this.soloElo <= 0) {
            this.soloElo = this.clampElo(legacyFallback);
        }
        if (this.duoElo <= 0) {
            this.duoElo = this.clampElo(legacyFallback);
        }
        if (this.soloWins == 0 && this.duoWins == 0 && this.wins > 0) {
            this.soloWins = this.wins;
        }
        if (this.soloLosses == 0 && this.duoLosses == 0 && this.losses > 0) {
            this.soloLosses = this.losses;
        }
        CombatRank fallbackCurrent = this.currentRank == null || this.currentRank.isBlank() ? defaultRank : CombatRank.fromString(this.currentRank);
        CombatRank combatRank = fallbackHighest = this.highestRank == null || this.highestRank.isBlank() ? fallbackCurrent : CombatRank.fromString(this.highestRank);
        if (this.soloCurrentRank == null || this.soloCurrentRank.isBlank()) {
            this.soloCurrentRank = fallbackCurrent.name();
        }
        if (this.duoCurrentRank == null || this.duoCurrentRank.isBlank()) {
            this.duoCurrentRank = fallbackCurrent.name();
        }
        if (this.soloHighestRank == null || this.soloHighestRank.isBlank()) {
            this.soloHighestRank = fallbackHighest.name();
        }
        if (this.duoHighestRank == null || this.duoHighestRank.isBlank()) {
            this.duoHighestRank = fallbackHighest.name();
        }
        this.syncLegacyFields();
    }

    public int getModeElo(boolean duoMode) {
        return duoMode ? this.duoElo : this.soloElo;
    }

    public void setModeElo(boolean duoMode, int value) {
        if (duoMode) {
            this.duoElo = this.clampElo(value);
        } else {
            this.soloElo = this.clampElo(value);
        }
        this.syncLegacyFields();
    }

    public int getSoloElo() {
        return this.soloElo;
    }

    public int getDuoElo() {
        return this.duoElo;
    }

    public int getModeWins(boolean duoMode) {
        return duoMode ? this.duoWins : this.soloWins;
    }

    public int getModeLosses(boolean duoMode) {
        return duoMode ? this.duoLosses : this.soloLosses;
    }

    public int getSoloWins() {
        return this.soloWins;
    }

    public int getSoloLosses() {
        return this.soloLosses;
    }

    public int getDuoWins() {
        return this.duoWins;
    }

    public int getDuoLosses() {
        return this.duoLosses;
    }

    public void incrementModeWins(boolean duoMode) {
        if (duoMode) {
            ++this.duoWins;
        } else {
            ++this.soloWins;
        }
        this.syncLegacyFields();
    }

    public void incrementModeLosses(boolean duoMode) {
        if (duoMode) {
            ++this.duoLosses;
        } else {
            ++this.soloLosses;
        }
        this.syncLegacyFields();
    }

    public CombatRank getModeCurrentRank(boolean duoMode) {
        return CombatRank.fromString(duoMode ? this.duoCurrentRank : this.soloCurrentRank);
    }

    public void setModeCurrentRank(boolean duoMode, CombatRank rank) {
        if (duoMode) {
            this.duoCurrentRank = rank.name();
        } else {
            this.soloCurrentRank = rank.name();
        }
        this.syncLegacyFields();
    }

    public CombatRank getSoloRankEnum() {
        return CombatRank.fromString(this.soloCurrentRank);
    }

    public CombatRank getDuoRankEnum() {
        return CombatRank.fromString(this.duoCurrentRank);
    }

    public CombatRank getModeHighestRank(boolean duoMode) {
        return CombatRank.fromString(duoMode ? this.duoHighestRank : this.soloHighestRank);
    }

    public void setModeHighestRank(boolean duoMode, CombatRank rank) {
        if (duoMode) {
            this.duoHighestRank = rank.name();
        } else {
            this.soloHighestRank = rank.name();
        }
        this.syncLegacyFields();
    }

    private void syncLegacyFields() {
        this.soloElo = this.clampElo(this.soloElo);
        this.duoElo = this.clampElo(this.duoElo);
        this.elo = Math.max(this.soloElo, this.duoElo);
        this.wins = Math.max(0, this.soloWins) + Math.max(0, this.duoWins);
        this.losses = Math.max(0, this.soloLosses) + Math.max(0, this.duoLosses);
        CombatRank soloRank = CombatRank.fromString(this.soloCurrentRank);
        CombatRank duoRank = CombatRank.fromString(this.duoCurrentRank);
        this.currentRank = this.higherRank(soloRank, duoRank).name();
        CombatRank soloHigh = CombatRank.fromString(this.soloHighestRank);
        CombatRank duoHigh = CombatRank.fromString(this.duoHighestRank);
        this.highestRank = this.higherRank(soloHigh, duoHigh).name();
    }

    private CombatRank higherRank(CombatRank first, CombatRank second) {
        return first.ordinal() >= second.ordinal() ? first : second;
    }

    private int clampElo(int raw) {
        return Math.max(0, Math.min(2000, raw));
    }
}
