package com.turtlehoarder.cobblemonchallenge.common.rank.bots;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonSyntaxException;
import com.turtlehoarder.cobblemonchallenge.common.CobblemonChallenge;
import com.turtlehoarder.cobblemonchallenge.common.rank.CombatRank;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

public class BotTeamLoader {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private final BotTeamValidator validator = new BotTeamValidator();
    private final BotTeamExampleGenerator exampleGenerator = new BotTeamExampleGenerator();

    public LoadResult load(Path teamsRoot, BotTeamService.TeamPoolConfig config) {
        BotTeamValidationReport report = new BotTeamValidationReport();
        EnumMap<CombatRank, List<BotTeam>> teams = new EnumMap<>(CombatRank.class);
        for (CombatRank rank : CombatRank.values()) {
            teams.put(rank, new ArrayList<>());
        }
        if (teamsRoot == null) {
            return new LoadResult(teams, report);
        }
        this.prepareFolders(teamsRoot, config);
        this.exampleGenerator.generate(teamsRoot, config);
        if (Files.notExists(teamsRoot, LinkOption.NOFOLLOW_LINKS)) {
            return new LoadResult(teams, report);
        }
        try (Stream<Path> stream = Files.walk(teamsRoot)) {
            stream.filter(path -> Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS))
                .filter(path -> path.getFileName().toString().toLowerCase().endsWith(".json"))
                .forEach(path -> this.loadTeamFile(teamsRoot, path, config, teams, report));
        }
        catch (IOException exception) {
            CobblemonChallenge.LOGGER.warn("Failed to scan rank bot teams at {}", teamsRoot, exception);
        }
        for (Map.Entry<CombatRank, List<BotTeam>> entry : teams.entrySet()) {
            entry.setValue(List.copyOf(entry.getValue()));
        }
        return new LoadResult(teams, report);
    }

    private void prepareFolders(Path teamsRoot, BotTeamService.TeamPoolConfig config) {
        if (config == null || !config.autoCreateFolders()) {
            return;
        }
        try {
            Files.createDirectories(teamsRoot);
            Files.createDirectories(teamsRoot.resolve("singles"));
            Files.createDirectories(teamsRoot.resolve("doubles"));
            for (CombatRank rank : CombatRank.values()) {
                Files.createDirectories(teamsRoot.resolve("singles").resolve(rank.name().toLowerCase()));
                Files.createDirectories(teamsRoot.resolve("doubles").resolve(rank.name().toLowerCase()));
            }
        }
        catch (IOException exception) {
            CobblemonChallenge.LOGGER.warn("Failed to create rank bot team folders at {}", teamsRoot, exception);
        }
    }

    private void loadTeamFile(Path teamsRoot, Path path, BotTeamService.TeamPoolConfig config, Map<CombatRank, List<BotTeam>> teams, BotTeamValidationReport report) {
        BotTeam team = null;
        try {
            BotTeam.BattleGroup group = this.resolveBattleGroup(teamsRoot, path);
            if (group == null) {
                CobblemonChallenge.LOGGER.warn("Skipping rank bot team outside singles/doubles folders: {}", path);
                return;
            }
            team = GSON.fromJson(Files.readString(path), BotTeam.class);
            if (team != null) {
                team.setBattleGroup(group);
            }
            List<String> errors = this.validator.validate(team, config, group);
            if (!errors.isEmpty()) {
                report.addInvalid(path, team, errors);
                CobblemonChallenge.LOGGER.warn("Skipping invalid rank bot team {}: {}", path, String.join("; ", errors));
                return;
            }
            teams.computeIfAbsent(team.getRank(), ignored -> new ArrayList<>()).add(team);
            report.addValid(path, team);
        }
        catch (JsonSyntaxException exception) {
            report.addInvalid(path, team, List.of("Invalid JSON: " + exception.getMessage()));
            CobblemonChallenge.LOGGER.warn("Skipping rank bot team with invalid JSON: {}", path, exception);
        }
        catch (Exception exception) {
            report.addInvalid(path, team, List.of("Failed to load team: " + exception.getMessage()));
            CobblemonChallenge.LOGGER.warn("Skipping rank bot team {} after load error", path, exception);
        }
    }

    private BotTeam.BattleGroup resolveBattleGroup(Path teamsRoot, Path path) {
        Path relative = teamsRoot.relativize(path);
        if (relative.getNameCount() < 3) {
            return null;
        }
        String group = relative.getName(0).toString().toLowerCase();
        return switch (group) {
            case "singles" -> BotTeam.BattleGroup.SINGLES;
            case "doubles" -> BotTeam.BattleGroup.DOUBLES;
            default -> null;
        };
    }

    public record LoadResult(Map<CombatRank, List<BotTeam>> teamsByRank, BotTeamValidationReport report) {
    }
}
