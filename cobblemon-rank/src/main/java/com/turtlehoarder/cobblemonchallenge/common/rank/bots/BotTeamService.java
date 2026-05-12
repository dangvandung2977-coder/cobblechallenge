package com.turtlehoarder.cobblemonchallenge.common.rank.bots;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.turtlehoarder.cobblemonchallenge.common.CobblemonChallenge;
import com.turtlehoarder.cobblemonchallenge.common.battle.ChallengeFormat;
import com.turtlehoarder.cobblemonchallenge.common.rank.CombatRank;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

public class BotTeamService {
    public static final BotTeamService INSTANCE = new BotTeamService();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path ROOT = Path.of("config", CobblemonChallenge.MODID, "rank-bots");
    private static final Path CONFIG_PATH = ROOT.resolve("config.json");
    private static final Path TEAMS_ROOT = ROOT.resolve("teams");
    private final BotTeamLoader loader = new BotTeamLoader();
    private volatile TeamPoolConfig config = TeamPoolConfig.defaults();
    private volatile Map<CombatRank, List<BotTeam>> teamsByRank = emptyTeamMap();
    private volatile Map<String, BotTeam> teamsById = Map.of();
    private volatile BotTeamValidationReport lastReport = new BotTeamValidationReport();

    private BotTeamService() {
    }

    public synchronized BotTeamValidationReport initialize() {
        return this.reload();
    }

    public synchronized BotTeamValidationReport reload() {
        this.config = this.loadConfig();
        BotTeamLoader.LoadResult result = this.loader.load(TEAMS_ROOT, this.config);
        this.teamsByRank = result.teamsByRank();
        this.teamsById = this.indexById(result.teamsByRank());
        this.lastReport = result.report();
        CobblemonChallenge.LOGGER.info("Loaded {} valid rank bot team(s), skipped {} invalid team file(s).", this.lastReport.getValidCount(), this.lastReport.getInvalidCount());
        return this.lastReport;
    }

    public BotTeamSelectionResult selectTeam(BotTeamSelectionContext context) {
        if (context == null || context.requestedRank() == null) {
            return BotTeamSelectionResult.failure("Missing requested rank.");
        }
        BotTeamSelectionResult exact = this.selectFromRank(context, context.requestedRank(), false);
        if (exact.success() || !this.config.fallbackToLowerRank()) {
            return exact;
        }
        CombatRank lower = previousRank(context.requestedRank());
        if (lower == null) {
            return exact;
        }
        BotTeamSelectionResult fallback = this.selectFromRank(context, lower, true);
        return fallback.success() ? fallback : BotTeamSelectionResult.failure(exact.reason());
    }

    public List<BotTeam> getTeams(CombatRank rank) {
        return this.teamsByRank.getOrDefault(rank, List.of());
    }

    public BotTeam getTeam(String id) {
        if (id == null) {
            return null;
        }
        return this.teamsById.get(id.toLowerCase(Locale.ROOT));
    }

    public TeamPoolConfig getConfig() {
        return this.config;
    }

    public BotTeamValidationReport getLastReport() {
        return this.lastReport;
    }

    public int getMinimumStrength(CombatRank rank) {
        return this.config.minStrength(rank);
    }

    private BotTeamSelectionResult selectFromRank(BotTeamSelectionContext context, CombatRank rank, boolean fallback) {
        List<BotTeam> baseTeams = this.teamsByRank.getOrDefault(rank, List.of());
        if (baseTeams.isEmpty()) {
            return BotTeamSelectionResult.failure("No valid teams loaded for " + rank.name() + ".");
        }
        String format = normalize(context.battleFormat());
        BotTeam.BattleGroup requestedGroup = groupForFormat(format);
        String difficultyMode = normalize(context.difficultyMode());
        ArrayList<BotTeam> candidates = new ArrayList<>();
        for (BotTeam team : baseTeams) {
            if (requestedGroup != null && team.getBattleGroup() != requestedGroup) {
                continue;
            }
            if (format != null && !isFormatCompatible(format, normalize(team.getFormat()))) {
                continue;
            }
            if (context.competitiveOnly() && !team.isCompetitive()) {
                continue;
            }
            if (team.getEstimatedStrength() < context.minimumEstimatedStrength()) {
                continue;
            }
            if (!difficultyAllows(difficultyMode, normalize(team.getMinDifficultyMode()))) {
                continue;
            }
            candidates.add(team);
        }
        if (candidates.isEmpty()) {
            return BotTeamSelectionResult.failure("No teams matched rank=" + rank.name() + ", format=" + format + ", minimumStrength=" + context.minimumEstimatedStrength() + ".");
        }
        List<String> recent = context.recentTeamIdsToAvoid().stream().map(value -> value.toLowerCase(Locale.ROOT)).toList();
        List<BotTeam> nonRecent = candidates.stream()
            .filter(team -> team.getId() == null || !recent.contains(team.getId().toLowerCase(Locale.ROOT)))
            .toList();
        if (!nonRecent.isEmpty()) {
            candidates = new ArrayList<>(nonRecent);
        }
        candidates.sort(Comparator.comparingInt((BotTeam team) -> this.selectionScore(context, team)).reversed());
        int topSize = this.topCandidateWindow(rank, candidates.size());
        BotTeam selected = this.pickWeighted(candidates.subList(0, topSize), context);
        String reason = (fallback ? "Selected one rank lower from " + rank.name() : "Selected from requested rank " + rank.name()) + " using top " + topSize + " weighted candidates.";
        return BotTeamSelectionResult.success(selected, reason, candidates.size());
    }

    private int selectionScore(BotTeamSelectionContext context, BotTeam team) {
        int score = Math.max(0, team.getDifficultyWeight()) * 4 + Math.max(0, team.getEstimatedStrength()) * 3;
        String requestedFormat = normalize(context.battleFormat());
        String teamFormat = normalize(team.getFormat());
        if (requestedFormat != null) {
            score += requestedFormat.equals(teamFormat) ? 40 : 15;
        }
        String requestedDifficulty = normalize(context.difficultyMode());
        String teamDifficulty = normalize(team.getMinDifficultyMode());
        if (requestedDifficulty != null && requestedDifficulty.equals(teamDifficulty)) {
            score += 20;
        }
        score += Math.min(25, team.getStrategyTags().size() * 4);
        if (team.getAiPlan() != null) {
            score += Math.min(18, team.getAiPlan().getOpenerTags().size() * 6);
            score += Math.min(18, team.getAiPlan().getMoveRules().getMoveWeights().size() * 2);
            score += Math.min(15, team.getAiPlan().getEarlyTurnPriorities().size() * 3);
        }
        if (groupForFormat(teamFormat) == BotTeam.BattleGroup.SINGLES) {
            int protectCount = this.countTeamMove(team, "protect");
            score -= protectCount * 18;
            if (protectCount > 1) {
                score -= (protectCount - 1) * 35;
            }
        }
        return score;
    }

    private int topCandidateWindow(CombatRank rank, int candidateCount) {
        if (candidateCount <= 1) {
            return 1;
        }
        CombatRank safeRank = rank == null ? CombatRank.BRONZE : rank;
        return Math.max(1, Math.min(candidateCount, switch (safeRank) {
            case BRONZE -> 5;
            case SILVER -> 4;
            case GOLD, PLATINUM -> 3;
            case DIAMOND, MASTER -> 2;
            case LEGEND -> 1;
        }));
    }

    private BotTeam pickWeighted(List<BotTeam> shortlist, BotTeamSelectionContext context) {
        if (shortlist == null || shortlist.isEmpty()) {
            return null;
        }
        if (shortlist.size() == 1) {
            return shortlist.get(0);
        }
        int totalWeight = 0;
        for (BotTeam team : shortlist) {
            totalWeight += Math.max(1, this.selectionScore(context, team));
        }
        int roll = ThreadLocalRandom.current().nextInt(totalWeight);
        int cumulative = 0;
        for (BotTeam team : shortlist) {
            cumulative += Math.max(1, this.selectionScore(context, team));
            if (roll < cumulative) {
                return team;
            }
        }
        return shortlist.get(0);
    }

    private int countTeamMove(BotTeam team, String moveId) {
        if (team == null || moveId == null || moveId.isBlank()) {
            return 0;
        }
        String normalizedMove = normalize(moveId);
        int count = 0;
        for (BotPokemonSpec pokemon : team.getPokemon()) {
            for (String move : pokemon.getMoves()) {
                if (normalizedMove.equals(normalize(move))) {
                    count++;
                }
            }
        }
        return count;
    }

    private Map<String, BotTeam> indexById(Map<CombatRank, List<BotTeam>> teamsByRank) {
        HashMap<String, BotTeam> indexed = new HashMap<>();
        for (List<BotTeam> teams : teamsByRank.values()) {
            for (BotTeam team : teams) {
                if (team.getId() != null && !team.getId().isBlank()) {
                    indexed.put(team.getId().toLowerCase(Locale.ROOT), team);
                }
            }
        }
        return Map.copyOf(indexed);
    }

    private TeamPoolConfig loadConfig() {
        try {
            Files.createDirectories(ROOT);
            if (Files.notExists(CONFIG_PATH, LinkOption.NOFOLLOW_LINKS)) {
                ConfigRoot defaults = ConfigRoot.defaults();
                Files.writeString(CONFIG_PATH, GSON.toJson(defaults));
                return defaults.rankBots.teams.sanitized();
            }
            ConfigRoot root = GSON.fromJson(Files.readString(CONFIG_PATH), ConfigRoot.class);
            if (root == null || root.rankBots == null || root.rankBots.teams == null) {
                return TeamPoolConfig.defaults();
            }
            return root.rankBots.teams.sanitized();
        }
        catch (IOException exception) {
            CobblemonChallenge.LOGGER.warn("Failed to load rank bot team config {}; defaults will be used.", CONFIG_PATH, exception);
            return TeamPoolConfig.defaults();
        }
        catch (Exception exception) {
            CobblemonChallenge.LOGGER.warn("Invalid rank bot team config {}; defaults will be used.", CONFIG_PATH, exception);
            return TeamPoolConfig.defaults();
        }
    }

    private static Map<CombatRank, List<BotTeam>> emptyTeamMap() {
        EnumMap<CombatRank, List<BotTeam>> map = new EnumMap<>(CombatRank.class);
        for (CombatRank rank : CombatRank.values()) {
            map.put(rank, List.of());
        }
        return map;
    }

    private static CombatRank previousRank(CombatRank rank) {
        if (rank == null || rank.ordinal() <= 0) {
            return null;
        }
        return CombatRank.values()[rank.ordinal() - 1];
    }

    private static String normalize(String value) {
        return value == null || value.isBlank() ? null : value.trim().toUpperCase(Locale.ROOT);
    }

    private static BotTeam.BattleGroup groupForFormat(String normalizedFormat) {
        if (normalizedFormat == null) {
            return null;
        }
        return normalizedFormat.contains("_DOUBLES_") ? BotTeam.BattleGroup.DOUBLES : BotTeam.BattleGroup.SINGLES;
    }

    private static boolean isFormatCompatible(String requestedFormat, String teamFormat) {
        if (requestedFormat == null) {
            return true;
        }
        if (requestedFormat.equals(teamFormat)) {
            return true;
        }
        if (teamFormat == null || groupForFormat(requestedFormat) != groupForFormat(teamFormat)) {
            return false;
        }
        ChallengeFormat requested = parseFormat(requestedFormat);
        ChallengeFormat team = parseFormat(teamFormat);
        return requested != null && team != null && team.getTotalPokemonSelected() >= requested.getTotalPokemonSelected();
    }

    private static ChallengeFormat parseFormat(String value) {
        if (value == null) {
            return null;
        }
        for (ChallengeFormat format : ChallengeFormat.values()) {
            if (format.name().equalsIgnoreCase(value)) {
                return format;
            }
        }
        return null;
    }

    private static boolean difficultyAllows(String requested, String minRequired) {
        if (minRequired == null || minRequired.isBlank()) {
            return true;
        }
        if (requested == null) {
            return false;
        }
        return difficultyValue(requested) >= difficultyValue(minRequired);
    }

    private static int difficultyValue(String value) {
        if (value == null) {
            return 0;
        }
        return switch (value.toUpperCase(Locale.ROOT)) {
            case "EASY" -> 1;
            case "NORMAL" -> 2;
            case "HARD" -> 3;
            case "ALWAYS_HARD" -> 4;
            default -> 2;
        };
    }

    private static class ConfigRoot {
        private RankBots rankBots = new RankBots();

        private static ConfigRoot defaults() {
            return new ConfigRoot();
        }
    }

    private static class RankBots {
        private TeamPoolConfig teams = TeamPoolConfig.defaults();
    }

    public static class TeamPoolConfig {
        private boolean autoCreateFolders = true;
        private boolean generateExampleTeams = true;
        private boolean overwriteExampleTeams;
        private boolean allowPartialTeams;
        private boolean strictValidation = true;
        private boolean competitiveOnlyByDefault = true;
        private boolean fallbackToLowerRank = true;
        private boolean enableTera;
        private boolean enableMega;
        private boolean enableZMove;
        private Map<String, Integer> minStrength = defaultMinStrength();

        public static TeamPoolConfig defaults() {
            return new TeamPoolConfig();
        }

        private TeamPoolConfig sanitized() {
            if (this.minStrength == null) {
                this.minStrength = defaultMinStrength();
            }
            Map<String, Integer> defaults = defaultMinStrength();
            for (Map.Entry<String, Integer> entry : defaults.entrySet()) {
                this.minStrength.putIfAbsent(entry.getKey(), entry.getValue());
            }
            return this;
        }

        public boolean autoCreateFolders() {
            return this.autoCreateFolders;
        }

        public boolean generateExampleTeams() {
            return this.generateExampleTeams;
        }

        public boolean overwriteExampleTeams() {
            return this.overwriteExampleTeams;
        }

        public boolean allowPartialTeams() {
            return this.allowPartialTeams;
        }

        public boolean strictValidation() {
            return this.strictValidation;
        }

        public boolean competitiveOnlyByDefault() {
            return this.competitiveOnlyByDefault;
        }

        public boolean fallbackToLowerRank() {
            return this.fallbackToLowerRank;
        }

        public boolean enableTera() {
            return this.enableTera;
        }

        public boolean enableMega() {
            return this.enableMega;
        }

        public boolean enableZMove() {
            return this.enableZMove;
        }

        public int minStrength(CombatRank rank) {
            CombatRank safeRank = rank == null ? CombatRank.BRONZE : rank;
            return Math.max(0, this.minStrength.getOrDefault(safeRank.name(), defaultMinStrength().get(safeRank.name())));
        }

        private static Map<String, Integer> defaultMinStrength() {
            HashMap<String, Integer> values = new HashMap<>();
            values.put("BRONZE", 40);
            values.put("SILVER", 50);
            values.put("GOLD", 65);
            values.put("PLATINUM", 72);
            values.put("DIAMOND", 80);
            values.put("MASTER", 88);
            values.put("LEGEND", 92);
            return values;
        }
    }
}
