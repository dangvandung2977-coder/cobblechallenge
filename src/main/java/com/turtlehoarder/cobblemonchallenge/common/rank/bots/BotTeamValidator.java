package com.turtlehoarder.cobblemonchallenge.common.rank.bots;

import com.turtlehoarder.cobblemonchallenge.common.CobblemonChallenge;
import com.turtlehoarder.cobblemonchallenge.common.battle.ChallengeFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class BotTeamValidator {
    private static boolean registryWarningLogged;

    public List<String> validate(BotTeam team, BotTeamService.TeamPoolConfig config, BotTeam.BattleGroup expectedGroup) {
        ArrayList<String> errors = new ArrayList<>();
        if (team == null) {
            errors.add("Team JSON did not produce a team object.");
            return errors;
        }
        if (team.getId() == null || team.getId().isBlank()) {
            errors.add("Team id cannot be empty.");
        }
        if (team.getRank() == null) {
            errors.add("Rank must be valid.");
        }
        ChallengeFormat format = this.parseFormat(team.getFormat());
        if (format == null) {
            errors.add("Format must be valid.");
        } else if (expectedGroup != null && expectedGroup != this.groupForFormat(format)) {
            errors.add("Format " + format.name() + " does not belong in the " + expectedGroup.name().toLowerCase() + " team folder.");
        }
        if (team.getEstimatedStrength() < 0 || team.getEstimatedStrength() > 100) {
            errors.add("estimatedStrength must be between 0 and 100.");
        }
        if (team.getDifficultyWeight() <= 0) {
            errors.add("difficultyWeight must be positive.");
        }
        List<BotPokemonSpec> pokemon = team.getPokemon();
        if (pokemon.isEmpty()) {
            errors.add("Team must have at least 1 Pokemon.");
        } else if (format != null && config != null && !config.allowPartialTeams() && pokemon.size() != format.getTotalPokemonSelected()) {
            errors.add(format.name() + " requires exactly " + format.getTotalPokemonSelected() + " Pokemon when partial teams are disabled.");
        }
        for (int index = 0; index < pokemon.size(); ++index) {
            this.validatePokemon(index, pokemon.get(index), errors);
        }
        this.validateAiPlan(team.getAiPlan(), errors);
        this.warnRegistryValidationUnavailable();
        return errors;
    }

    private void validatePokemon(int index, BotPokemonSpec pokemon, List<String> errors) {
        String prefix = "Pokemon #" + (index + 1) + ": ";
        if (pokemon == null) {
            errors.add(prefix + "entry cannot be null.");
            return;
        }
        if (pokemon.getSpecies() == null || pokemon.getSpecies().isBlank()) {
            errors.add(prefix + "species cannot be empty.");
        }
        if (pokemon.getMoves().isEmpty()) {
            errors.add(prefix + "moves cannot be empty.");
        }
        BotPokemonSpec.EVs evs = pokemon.getEvs();
        if (evs.total() > 510) {
            errors.add(prefix + "EV total must be <= 510.");
        }
        this.validateEv(prefix + "hp EV", evs.hp(), errors);
        this.validateEv(prefix + "atk EV", evs.atk(), errors);
        this.validateEv(prefix + "def EV", evs.def(), errors);
        this.validateEv(prefix + "spa EV", evs.spa(), errors);
        this.validateEv(prefix + "spd EV", evs.spd(), errors);
        this.validateEv(prefix + "spe EV", evs.spe(), errors);
        BotPokemonSpec.IVs ivs = pokemon.getIvs();
        this.validateIv(prefix + "hp IV", ivs.hp(), errors);
        this.validateIv(prefix + "atk IV", ivs.atk(), errors);
        this.validateIv(prefix + "def IV", ivs.def(), errors);
        this.validateIv(prefix + "spa IV", ivs.spa(), errors);
        this.validateIv(prefix + "spd IV", ivs.spd(), errors);
        this.validateIv(prefix + "spe IV", ivs.spe(), errors);
    }

    private void validateAiPlan(BotTeamAiPlan aiPlan, List<String> errors) {
        if (aiPlan == null) {
            return;
        }
        for (Map.Entry<String, Integer> entry : aiPlan.getMoveRules().getMoveWeights().entrySet()) {
            if (entry.getKey() == null || entry.getKey().isBlank()) {
                errors.add("aiPlan.moveRules.moveWeights cannot contain an empty move id.");
            }
            if (entry.getValue() == null || entry.getValue() < 0) {
                errors.add("aiPlan.moveRules.moveWeights." + entry.getKey() + " must be >= 0.");
            }
        }
        this.validatePercent("aiPlan.switchRules.switchOutBelowHpPercent", aiPlan.getSwitchRules().switchOutBelowHpPercent(), errors);
        this.validatePercent("aiPlan.switchRules.preserveBelowHpPercent", aiPlan.getSwitchRules().preserveBelowHpPercent(), errors);
        this.validatePercent("aiPlan.protectRules.protectBelowHpPercent", aiPlan.getProtectRules().protectBelowHpPercent(), errors);
    }

    private void validatePercent(String label, int value, List<String> errors) {
        if (value < 0 || value > 100) {
            errors.add(label + " must be between 0 and 100.");
        }
    }

    private ChallengeFormat parseFormat(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String trimmed = value.trim();
        for (ChallengeFormat format : ChallengeFormat.values()) {
            if (format.name().equals(trimmed) || format.name().equalsIgnoreCase(trimmed)) {
                return format;
            }
        }
        return null;
    }

    private BotTeam.BattleGroup groupForFormat(ChallengeFormat format) {
        if (format == null) {
            return BotTeam.BattleGroup.SINGLES;
        }
        return format.name().contains("_DOUBLES_") ? BotTeam.BattleGroup.DOUBLES : BotTeam.BattleGroup.SINGLES;
    }

    private void validateEv(String label, int value, List<String> errors) {
        if (value < 0 || value > 252) {
            errors.add(label + " must be between 0 and 252.");
        }
    }

    private void validateIv(String label, int value, List<String> errors) {
        if (value < 0 || value > 31) {
            errors.add(label + " must be between 0 and 31.");
        }
    }

    private void warnRegistryValidationUnavailable() {
        if (!registryWarningLogged) {
            registryWarningLogged = true;
            CobblemonChallenge.LOGGER.warn("Rank bot team validation is using basic JSON checks only; Cobblemon species/move/ability/item registry validation is not available in this loader path.");
        }
    }
}
