package com.turtlehoarder.cobblemonchallenge.common.rank.bots;

import com.turtlehoarder.cobblemonchallenge.common.battle.ChallengeFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class BotTeamStrategyPlanner {
    public static final BotTeamStrategyPlanner INSTANCE = new BotTeamStrategyPlanner();

    private BotTeamStrategyPlanner() {
    }

    public List<BotPokemonSpec> orderForBattle(BotTeam team, ChallengeFormat format) {
        if (team == null || team.getPokemon().isEmpty()) {
            return List.of();
        }
        List<BotPokemonSpec> pokemon = team.getPokemon();
        int leadCount = this.isDoubles(format) ? Math.min(2, pokemon.size()) : 1;
        ArrayList<BotPokemonSpec> ordered = new ArrayList<>();
        HashSet<BotPokemonSpec> used = new HashSet<>();
        if (leadCount == 2) {
            BotPokemonSpec first = this.pickDoublesFirstLead(team, pokemon);
            this.addIfPresent(first, ordered, used);
            BotPokemonSpec second = this.pickDoublesSecondLead(team, pokemon, used, first);
            this.addIfPresent(second, ordered, used);
        } else {
            this.addIfPresent(this.pickSinglesLead(team, pokemon), ordered, used);
        }
        pokemon.stream()
            .filter(mon -> !used.contains(mon))
            .sorted(Comparator.comparingInt((BotPokemonSpec mon) -> this.generalBattleScore(team, mon)).reversed())
            .forEach(ordered::add);
        return ordered;
    }

    private BotPokemonSpec pickSinglesLead(BotTeam team, List<BotPokemonSpec> pokemon) {
        return pokemon.stream()
            .max(Comparator.comparingInt(mon -> this.preferredLeadScore(team, mon) + this.singlesLeadScore(team, mon)))
            .orElse(pokemon.get(0));
    }

    private BotPokemonSpec pickDoublesFirstLead(BotTeam team, List<BotPokemonSpec> pokemon) {
        if (this.teamHasTag(team, "trickroom", "trick_room")) {
            return pokemon.stream()
                .max(Comparator.comparingInt(mon -> this.preferredLeadScore(team, mon) + this.trickRoomSetterScore(mon)))
                .orElse(pokemon.get(0));
        }
        if (this.teamHasTag(team, "tailwind")) {
            return pokemon.stream()
                .max(Comparator.comparingInt(mon -> this.preferredLeadScore(team, mon) + this.tailwindSetterScore(mon)))
                .orElse(pokemon.get(0));
        }
        return pokemon.stream()
            .max(Comparator.comparingInt(mon -> this.preferredLeadScore(team, mon) + this.doublesLeadScore(team, mon)))
            .orElse(pokemon.get(0));
    }

    private BotPokemonSpec pickDoublesSecondLead(BotTeam team, List<BotPokemonSpec> pokemon, Set<BotPokemonSpec> used, BotPokemonSpec first) {
        if (this.teamHasTag(team, "trickroom", "trick_room")) {
            return pokemon.stream()
                .filter(mon -> !used.contains(mon))
                .max(Comparator.comparingInt(mon -> this.trickRoomPartnerScore(mon)))
                .orElse(null);
        }
        if (this.teamHasTag(team, "tailwind")) {
            return pokemon.stream()
                .filter(mon -> !used.contains(mon))
                .max(Comparator.comparingInt(mon -> this.tailwindPartnerScore(mon)))
                .orElse(null);
        }
        return pokemon.stream()
            .filter(mon -> !used.contains(mon))
            .max(Comparator.comparingInt(mon -> this.doublesPartnerScore(team, mon, first)))
            .orElse(null);
    }

    private int preferredLeadScore(BotTeam team, BotPokemonSpec mon) {
        int score = 0;
        if (team.getAiPlan() != null) {
            for (String openerTag : team.getAiPlan().getOpenerTags()) {
                if (this.hasTagOrRole(mon, openerTag)) {
                    score += 90;
                }
            }
        }
        for (String preferredTag : team.getPreferredLeadTags()) {
            if (this.hasTagOrRole(mon, preferredTag)) {
                score += 80;
            }
        }
        if (this.hasTagOrRole(mon, "lead")) {
            score += 60;
        }
        if (this.hasTagOrRole(mon, "pivot")) {
            score += 30;
        }
        return score;
    }

    private int singlesLeadScore(BotTeam team, BotPokemonSpec mon) {
        int score = this.generalBattleScore(team, mon);
        if (this.hasAnyMove(mon, "stealthrock", "spikes", "toxicspikes", "stickyweb")) {
            score += 70;
        }
        if (this.hasAnyMove(mon, "uturn", "voltswitch", "flipturn", "partingshot")) {
            score += 50;
        }
        if (this.hasTagOrRole(mon, "wall_break", "wallbreaker", "pressure")) {
            score += 30;
        }
        return score;
    }

    private int doublesLeadScore(BotTeam team, BotPokemonSpec mon) {
        int score = this.generalBattleScore(team, mon);
        if (this.hasAnyMove(mon, "tailwind", "trickroom", "fakeout", "followme", "ragepowder")) {
            score += 70;
        }
        if (this.hasAnyMove(mon, "protect", "wideguard", "quickguard")) {
            score += 25;
        }
        if (this.hasTagOrRole(mon, "support", "speed_control", "pivot")) {
            score += 45;
        }
        return score;
    }

    private int doublesPartnerScore(BotTeam team, BotPokemonSpec mon, BotPokemonSpec first) {
        int score = this.generalBattleScore(team, mon);
        if (this.hasTagOrRole(mon, "sweeper", "attacker", "wall_break", "spread")) {
            score += 55;
        }
        if (this.hasAnyMove(mon, "protect")) {
            score += 25;
        }
        if (first != null && this.hasAnyMove(first, "earthquake") && this.hasTagOrRole(mon, "flying", "levitate")) {
            score += 45;
        }
        return score;
    }

    private int tailwindSetterScore(BotPokemonSpec mon) {
        int score = 0;
        if (this.hasAnyMove(mon, "tailwind")) {
            score += 160;
        }
        if (this.hasTagOrRole(mon, "tailwind", "speed_control", "support", "lead")) {
            score += 80;
        }
        if (this.hasAnyMove(mon, "protect", "followme", "ragepowder", "fakeout")) {
            score += 35;
        }
        return score + this.speedEvScore(mon);
    }

    private int tailwindPartnerScore(BotPokemonSpec mon) {
        int score = 0;
        if (this.hasTagOrRole(mon, "sweeper", "attacker", "wall_break", "spread")) {
            score += 80;
        }
        if (this.hasAnyMove(mon, "heatwave", "rockslide", "earthquake", "surf", "dazzlinggleam", "blizzard", "discharge")) {
            score += 70;
        }
        if (this.hasAnyMove(mon, "protect")) {
            score += 25;
        }
        return score + this.speedEvScore(mon);
    }

    private int trickRoomSetterScore(BotPokemonSpec mon) {
        int score = 0;
        if (this.hasAnyMove(mon, "trickroom")) {
            score += 180;
        }
        if (this.hasTagOrRole(mon, "trickroom", "trick_room", "support", "bulky")) {
            score += 80;
        }
        if (this.hasAnyMove(mon, "protect", "followme", "ragepowder", "fakeout")) {
            score += 35;
        }
        return score + this.bulkScore(mon) + this.lowSpeedScore(mon);
    }

    private int trickRoomPartnerScore(BotPokemonSpec mon) {
        int score = 0;
        if (this.hasTagOrRole(mon, "slow", "bulky", "wall_break", "spread", "attacker")) {
            score += 80;
        }
        if (this.hasAnyMove(mon, "rockslide", "earthquake", "heatwave", "dazzlinggleam", "protect")) {
            score += 50;
        }
        return score + this.bulkScore(mon) + this.lowSpeedScore(mon);
    }

    private int generalBattleScore(BotTeam team, BotPokemonSpec mon) {
        int score = 0;
        for (String strategyTag : team.getStrategyTags()) {
            if (this.hasTagOrRole(mon, strategyTag)) {
                score += 25;
            }
        }
        if (this.hasTagOrRole(mon, "win_condition", "setup", "sweeper", "cleanup")) {
            score += 25;
        }
        if (this.hasAnyMove(mon, "swordsdance", "nastyplot", "dragondance", "calmmind", "quiverdance")) {
            score += 20;
        }
        if (this.hasAnyMove(mon, "protect")) {
            score += 10;
        }
        score += this.gimmickScore(mon);
        return score;
    }

    private int gimmickScore(BotPokemonSpec mon) {
        BotTeamService.TeamPoolConfig config = BotTeamService.INSTANCE.getConfig();
        boolean tera = config.enableTera() && mon.hasTeraMetadata();
        boolean mega = config.enableMega() && mon.hasMegaMetadata();
        boolean zMove = config.enableZMove() && mon.hasZMoveMetadata();
        if (!tera && !mega && !zMove) {
            return 0;
        }
        int score = 25 + Math.min(100, Math.max(0, mon.getGimmickPriority()));
        if (mega) {
            score += 35;
        }
        if (zMove) {
            score += 30;
        }
        if (tera) {
            score += 25;
        }
        if (this.hasTagOrRole(mon, "win_condition", "setup", "sweeper", "cleanup", "late_game")) {
            score += 25;
        }
        return score;
    }

    private int speedEvScore(BotPokemonSpec mon) {
        return Math.min(40, mon.getEvs().spe() / 6);
    }

    private int lowSpeedScore(BotPokemonSpec mon) {
        return Math.max(0, 40 - mon.getEvs().spe() / 6);
    }

    private int bulkScore(BotPokemonSpec mon) {
        BotPokemonSpec.EVs evs = mon.getEvs();
        return Math.min(60, (evs.hp() + evs.def() + evs.spd()) / 12);
    }

    private boolean hasTagOrRole(BotPokemonSpec mon, String... rawTags) {
        for (String rawTag : rawTags) {
            String tag = normalize(rawTag);
            if (tag.isBlank()) {
                continue;
            }
            if (normalize(mon.getRole()).contains(tag)) {
                return true;
            }
            if (this.gimmickMatches(mon, tag)) {
                return true;
            }
            for (String monTag : mon.getTags()) {
                if (normalize(monTag).contains(tag)) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean gimmickMatches(BotPokemonSpec mon, String tag) {
        BotTeamService.TeamPoolConfig config = BotTeamService.INSTANCE.getConfig();
        if (tag.equals("gimmick")) {
            return (config.enableTera() && mon.hasTeraMetadata()) || (config.enableMega() && mon.hasMegaMetadata()) || (config.enableZMove() && mon.hasZMoveMetadata());
        }
        if ((tag.equals("tera") || tag.equals("terastallize") || tag.equals("terastal")) && config.enableTera()) {
            return mon.hasTeraMetadata();
        }
        if ((tag.equals("mega") || tag.equals("megaevolve") || tag.equals("megaevolution")) && config.enableMega()) {
            return mon.hasMegaMetadata();
        }
        if ((tag.equals("zmove") || tag.equals("zcrystal")) && config.enableZMove()) {
            return mon.hasZMoveMetadata();
        }
        String teraType = normalize(mon.getTeraType());
        if (config.enableTera() && !teraType.isBlank() && (tag.equals("tera" + teraType) || tag.equals(teraType + "tera"))) {
            return true;
        }
        return false;
    }

    private boolean teamHasTag(BotTeam team, String... rawTags) {
        List<String> tags = new ArrayList<>();
        tags.addAll(team.getStrategyTags());
        if (team.getWinPlan() != null) {
            tags.addAll(team.getWinPlan().getEarlyGame());
            tags.addAll(team.getWinPlan().getMidGame());
            tags.addAll(team.getWinPlan().getLateGame());
        }
        if (team.getAiPlan() != null) {
            tags.add(team.getAiPlan().getArchetype());
            tags.add(team.getAiPlan().getBattleStyle());
            tags.addAll(team.getAiPlan().getOpenerTags());
            tags.addAll(team.getAiPlan().getEarlyTurnPriorities());
            tags.addAll(team.getAiPlan().getMidGamePriorities());
            tags.addAll(team.getAiPlan().getLateGamePriorities());
            tags.addAll(team.getAiPlan().getPreserveRoles());
            tags.addAll(team.getAiPlan().getMoveRules().getEarlySetupMoves());
            tags.addAll(team.getAiPlan().getMoveRules().getSpreadMoves());
            tags.addAll(team.getAiPlan().getMoveRules().getPriorityMoves());
            tags.addAll(team.getAiPlan().getMoveRules().getMoveWeights().keySet());
        }
        for (String teamTag : tags) {
            String normalized = normalize(teamTag);
            for (String rawTag : rawTags) {
                if (normalized.contains(normalize(rawTag))) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean hasAnyMove(BotPokemonSpec mon, String... rawMoves) {
        for (String move : mon.getMoves()) {
            String normalizedMove = normalize(move);
            for (String rawMove : rawMoves) {
                if (normalizedMove.equals(normalize(rawMove))) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean isDoubles(ChallengeFormat format) {
        return format != null && format.name().contains("_DOUBLES_");
    }

    private void addIfPresent(BotPokemonSpec pokemon, List<BotPokemonSpec> ordered, Set<BotPokemonSpec> used) {
        if (pokemon != null && used.add(pokemon)) {
            ordered.add(pokemon);
        }
    }

    private static String normalize(String value) {
        return value == null ? "" : value.toLowerCase(Locale.ROOT).replace("_", "").replace("-", "").replace(" ", "");
    }
}
