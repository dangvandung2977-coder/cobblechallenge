package com.turtlehoarder.cobblemonchallenge.common.rank.bots;

import java.util.List;
import java.util.Map;

public class BotTeamAiPlan {
    private String archetype;
    private String battleStyle;
    private List<String> openerTags = List.of();
    private List<String> earlyTurnPriorities = List.of();
    private List<String> midGamePriorities = List.of();
    private List<String> lateGamePriorities = List.of();
    private List<String> preserveRoles = List.of();
    private MoveRules moveRules = new MoveRules();
    private TargetRules targetRules = new TargetRules();
    private SwitchRules switchRules = new SwitchRules();
    private ProtectRules protectRules = new ProtectRules();

    public String getArchetype() {
        return this.archetype;
    }

    public String getBattleStyle() {
        return this.battleStyle;
    }

    public List<String> getOpenerTags() {
        return this.openerTags == null ? List.of() : this.openerTags;
    }

    public List<String> getEarlyTurnPriorities() {
        return this.earlyTurnPriorities == null ? List.of() : this.earlyTurnPriorities;
    }

    public List<String> getMidGamePriorities() {
        return this.midGamePriorities == null ? List.of() : this.midGamePriorities;
    }

    public List<String> getLateGamePriorities() {
        return this.lateGamePriorities == null ? List.of() : this.lateGamePriorities;
    }

    public List<String> getPreserveRoles() {
        return this.preserveRoles == null ? List.of() : this.preserveRoles;
    }

    public MoveRules getMoveRules() {
        return this.moveRules == null ? new MoveRules() : this.moveRules;
    }

    public TargetRules getTargetRules() {
        return this.targetRules == null ? new TargetRules() : this.targetRules;
    }

    public SwitchRules getSwitchRules() {
        return this.switchRules == null ? new SwitchRules() : this.switchRules;
    }

    public ProtectRules getProtectRules() {
        return this.protectRules == null ? new ProtectRules() : this.protectRules;
    }

    public static class MoveRules {
        private Map<String, Integer> moveWeights = Map.of();
        private List<String> earlySetupMoves = List.of();
        private List<String> spreadMoves = List.of();
        private List<String> priorityMoves = List.of();

        public Map<String, Integer> getMoveWeights() {
            return this.moveWeights == null ? Map.of() : this.moveWeights;
        }

        public List<String> getEarlySetupMoves() {
            return this.earlySetupMoves == null ? List.of() : this.earlySetupMoves;
        }

        public List<String> getSpreadMoves() {
            return this.spreadMoves == null ? List.of() : this.spreadMoves;
        }

        public List<String> getPriorityMoves() {
            return this.priorityMoves == null ? List.of() : this.priorityMoves;
        }
    }

    public static class TargetRules {
        private boolean preferKoTarget = true;
        private boolean preferLowHpTarget = true;
        private boolean focusFireInDoubles = true;
        private boolean avoidImmuneTargets = true;

        public boolean preferKoTarget() {
            return this.preferKoTarget;
        }

        public boolean preferLowHpTarget() {
            return this.preferLowHpTarget;
        }

        public boolean focusFireInDoubles() {
            return this.focusFireInDoubles;
        }

        public boolean avoidImmuneTargets() {
            return this.avoidImmuneTargets;
        }
    }

    public static class SwitchRules {
        private boolean allowStrategicSwitching = true;
        private int switchOutBelowHpPercent = 25;
        private int preserveBelowHpPercent = 35;
        private List<String> switchOutTags = List.of("bad_matchup", "threatened");

        public boolean allowStrategicSwitching() {
            return this.allowStrategicSwitching;
        }

        public int switchOutBelowHpPercent() {
            return this.switchOutBelowHpPercent;
        }

        public int preserveBelowHpPercent() {
            return this.preserveBelowHpPercent;
        }

        public List<String> getSwitchOutTags() {
            return this.switchOutTags == null ? List.of() : this.switchOutTags;
        }
    }

    public static class ProtectRules {
        private boolean useProtectInDoubles = true;
        private int protectBelowHpPercent = 35;
        private boolean protectKeySetupPartner = true;
        private boolean punishExpectedDoubleTarget = true;

        public boolean useProtectInDoubles() {
            return this.useProtectInDoubles;
        }

        public int protectBelowHpPercent() {
            return this.protectBelowHpPercent;
        }

        public boolean protectKeySetupPartner() {
            return this.protectKeySetupPartner;
        }

        public boolean punishExpectedDoubleTarget() {
            return this.punishExpectedDoubleTarget;
        }
    }
}
