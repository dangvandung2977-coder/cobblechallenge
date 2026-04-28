package com.turtlehoarder.cobblemonchallenge.common.rank.bots;

import com.turtlehoarder.cobblemonchallenge.common.rank.CombatRank;
import java.util.List;

public class BotTeam {
    private String id;
    private CombatRank rank;
    private String format;
    private boolean competitive;
    private int estimatedStrength;
    private int difficultyWeight;
    private String minDifficultyMode;
    private List<String> strategyTags = List.of();
    private List<String> preferredLeadTags = List.of();
    private WinPlan winPlan;
    private BotTeamAiPlan aiPlan;
    private List<BotPokemonSpec> pokemon = List.of();
    private transient BattleGroup battleGroup = BattleGroup.SINGLES;

    public String getId() {
        return this.id;
    }

    public CombatRank getRank() {
        return this.rank;
    }

    public String getFormat() {
        return this.format;
    }

    public boolean isCompetitive() {
        return this.competitive;
    }

    public int getEstimatedStrength() {
        return this.estimatedStrength;
    }

    public int getDifficultyWeight() {
        return this.difficultyWeight;
    }

    public String getMinDifficultyMode() {
        return this.minDifficultyMode;
    }

    public List<String> getStrategyTags() {
        return this.strategyTags == null ? List.of() : this.strategyTags;
    }

    public List<String> getPreferredLeadTags() {
        return this.preferredLeadTags == null ? List.of() : this.preferredLeadTags;
    }

    public WinPlan getWinPlan() {
        return this.winPlan;
    }

    public BotTeamAiPlan getAiPlan() {
        return this.aiPlan;
    }

    public List<BotPokemonSpec> getPokemon() {
        return this.pokemon == null ? List.of() : this.pokemon;
    }

    public String getDisplayName() {
        return this.id == null || this.id.isBlank() ? "Ranked Bot" : this.id;
    }

    public BattleGroup getBattleGroup() {
        return this.battleGroup == null ? BattleGroup.SINGLES : this.battleGroup;
    }

    public void setBattleGroup(BattleGroup battleGroup) {
        this.battleGroup = battleGroup == null ? BattleGroup.SINGLES : battleGroup;
    }

    public enum BattleGroup {
        SINGLES,
        DOUBLES
    }

    public static class WinPlan {
        private String primary;
        private List<String> earlyGame = List.of();
        private List<String> midGame = List.of();
        private List<String> lateGame = List.of();

        public String getPrimary() {
            return this.primary;
        }

        public List<String> getEarlyGame() {
            return this.earlyGame == null ? List.of() : this.earlyGame;
        }

        public List<String> getMidGame() {
            return this.midGame == null ? List.of() : this.midGame;
        }

        public List<String> getLateGame() {
            return this.lateGame == null ? List.of() : this.lateGame;
        }
    }
}
