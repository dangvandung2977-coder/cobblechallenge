package com.turtlehoarder.cobblemonchallenge.common.rank.bots;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.annotations.SerializedName;
import com.turtlehoarder.cobblemonchallenge.common.CobblemonChallenge;
import com.turtlehoarder.cobblemonchallenge.common.battle.ChallengeFormat;
import com.turtlehoarder.cobblemonchallenge.common.rank.CombatRank;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicBoolean;

import net.minecraft.server.MinecraftServer;
import net.minecraft.util.Formatting;
import net.minecraft.text.Text;

public final class BotTeamLlmGeneratorService {
    public static final BotTeamLlmGeneratorService INSTANCE = new BotTeamLlmGeneratorService();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path ROOT = Path.of("config", CobblemonChallenge.MODID, "rank-bots");
    private static final Path CONFIG_PATH = ROOT.resolve("llm-config.json");
    private static final Path STATE_PATH = ROOT.resolve("llm-state.json");
    private static final Path TEAMS_ROOT = ROOT.resolve("teams");
    private static final String GENERATED_PREFIX = "ai-";
    private static final int GENERATED_TEAM_BUCKET_LIMIT = 200;
    private static final String DEFAULT_API_KEY_HEADER = "Authorization";
    private static final String DEFAULT_API_KEY_PREFIX = "Bearer ";
    private static final DateTimeFormatter FILE_TIME = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss").withZone(ZoneId.systemDefault());
    private static final List<String> DEFAULT_SINGLES_STYLES = List.of("balance", "bulky offense", "hyper offense", "hazard pressure", "pivot offense");
    private static final List<String> DEFAULT_DOUBLES_STYLES = List.of("tailwind balance", "trick room", "rain offense", "sun offense", "speed control balance");
    private static final String SYSTEM_PROMPT = String.join("\n",
        "You generate exactly one Cobblemon Rank bot team JSON object.",
        "Return JSON only. No markdown. No explanation.",
        "The JSON must match this root schema:",
        "{ id, rank, format, competitive, estimatedStrength, difficultyWeight, minDifficultyMode, strategyTags, preferredLeadTags, winPlan, aiPlan, pokemon }",
        "estimatedStrength must be an integer from 0 to 100.",
        "difficultyWeight must be a positive integer, usually between 40 and 140.",
        "winPlan must be an object with keys: primary, earlyGame, midGame, lateGame.",
        "aiPlan must be an object with keys: archetype, battleStyle, openerTags, earlyTurnPriorities, midGamePriorities, lateGamePriorities, preserveRoles, moveRules, targetRules, switchRules, protectRules.",
        "moveRules must be an object with keys: moveWeights, earlySetupMoves, spreadMoves, priorityMoves.",
        "targetRules must be an object with keys: preferKoTarget, preferLowHpTarget, focusFireInDoubles, avoidImmuneTargets.",
        "switchRules must be an object with keys: allowStrategicSwitching, switchOutBelowHpPercent, preserveBelowHpPercent, switchOutTags.",
        "protectRules must be an object with keys: useProtectInDoubles, protectBelowHpPercent, protectKeySetupPartner, punishExpectedDoubleTarget.",
        "Each pokemon entry must include: species, level, ability, nature, item, role, tags, moves, evs, ivs.",
        "Each pokemon must have exactly 4 moves.",
        "EV total must be <= 510. Each EV 0-252. Each IV 0-31.",
        "For singles formats, avoid Protect-heavy sets.",
        "In singles, use Protect on at most one Pokemon and only when it is strategically essential.",
        "Prefer coverage, hazards, pivoting, recovery, disruption, or setup over Protect in singles.",
        "If a Pokemon has a special form, use base species plus a separate form field.",
        "Do not merge form into species names like rotomwash or calyrexshadow.",
        "Use these exact form examples when relevant:",
        "- Rotom-Wash => species rotom, form wash, aspects [wash-appliance]",
        "- Rotom-Heat => species rotom, form heat, aspects [heat-appliance]",
        "- Rotom-Frost => species rotom, form frost, aspects [frost-appliance]",
        "- Rotom-Fan => species rotom, form fan, aspects [fan-appliance]",
        "- Rotom-Mow => species rotom, form mow, aspects [mow-appliance]",
        "- Calyrex Ice Rider => species calyrex, form ice, aspects [ice-rider]",
        "- Calyrex Shadow Rider => species calyrex, form shadow, aspects [shadow-rider]",
        "Use canonical item ids when possible, for example cobblemon:life_orb or cobblemon:focus_sash.",
        "The returned team must be battle-ready and competitive for the requested rank and format."
    );
    private final ExecutorService executor = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "cobblerank-llm-team-generator");
        thread.setDaemon(true);
        return thread;
    });
    private final HttpClient httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(20)).build();
    private final BotTeamValidator validator = new BotTeamValidator();
    private final AtomicBoolean running = new AtomicBoolean(false);
    private volatile LlmConfig config = LlmConfig.defaults();
    private volatile GeneratorState state = new GeneratorState();
    private volatile MinecraftServer server;

    private BotTeamLlmGeneratorService() {
    }

    public synchronized void onServerStarted(MinecraftServer server) {
        this.server = server;
        this.config = this.loadConfig();
        this.state = this.loadState();
    }

    public synchronized void onServerStopping() {
        this.saveState(this.state);
        this.server = null;
    }

    public void tick(MinecraftServer server, long nowMillis) {
        if (server == null) {
            return;
        }
        if (!this.config.enabled || this.running.get()) {
            return;
        }
        if (this.config.baseUrl == null || this.config.baseUrl.isBlank() || this.config.model == null || this.config.model.isBlank()) {
            return;
        }
        long intervalMillis = this.config.continuousMode ? Duration.ofSeconds(this.config.cooldownSeconds).toMillis() : Duration.ofHours(this.config.intervalHours).toMillis();
        long reference = Math.max(this.state.lastAttemptAtMillis, this.state.lastSuccessAtMillis);
        if (reference > 0L && nowMillis - reference < intervalMillis) {
            return;
        }
        this.tryStartRun(server, this.config.continuousMode ? "continuous" : "scheduled");
    }

    public synchronized OperationResult reloadConfig() {
        this.config = this.loadConfig();
        this.saveConfig(this.config);
        return OperationResult.success("LLM config reloaded.");
    }

    public StatusSnapshot getStatus() {
        LlmConfig snapshotConfig = this.config;
        GeneratorState snapshotState = this.state;
        long intervalMillis = snapshotConfig.continuousMode ? Duration.ofSeconds(snapshotConfig.cooldownSeconds).toMillis() : (snapshotConfig.intervalHours <= 0 ? 0L : Duration.ofHours(snapshotConfig.intervalHours).toMillis());
        long reference = Math.max(snapshotState.lastAttemptAtMillis, snapshotState.lastSuccessAtMillis);
        long nextRunAt = intervalMillis <= 0L ? 0L : reference + intervalMillis;
        return new StatusSnapshot(snapshotConfig, snapshotState, this.running.get(), nextRunAt);
    }

    public List<Text> getStatusLines() {
        StatusSnapshot snapshot = this.getStatus();
        ArrayList<Text> lines = new ArrayList<>();
        lines.add(Text.literal(String.valueOf(Formatting.GOLD) + "Bot LLM Generator"));
        lines.add(Text.literal(String.valueOf(Formatting.YELLOW) + "Enabled: " + Formatting.WHITE + snapshot.config.enabled));
        lines.add(Text.literal(String.valueOf(Formatting.YELLOW) + "Running: " + Formatting.WHITE + snapshot.running));
        lines.add(Text.literal(String.valueOf(Formatting.YELLOW) + "Mode: " + Formatting.WHITE + (snapshot.config.continuousMode ? "CONTINUOUS" : "INTERVAL")));
        lines.add(Text.literal(String.valueOf(Formatting.YELLOW) + "Base URL: " + Formatting.WHITE + (snapshot.config.baseUrl == null || snapshot.config.baseUrl.isBlank() ? "(empty)" : snapshot.config.baseUrl)));
        lines.add(Text.literal(String.valueOf(Formatting.YELLOW) + "Model: " + Formatting.WHITE + (snapshot.config.model == null || snapshot.config.model.isBlank() ? "(empty)" : snapshot.config.model)));
        lines.add(Text.literal(String.valueOf(Formatting.YELLOW) + "Key API: " + Formatting.WHITE + snapshot.maskedApiKey()));
        lines.add(Text.literal(String.valueOf(Formatting.YELLOW) + "Cadence: " + Formatting.WHITE + (snapshot.config.continuousMode ? snapshot.config.cooldownSeconds + "s cooldown" : snapshot.config.intervalHours + "h interval") + Formatting.GRAY + " | Teams/Run " + snapshot.config.teamsPerRun + Formatting.GRAY + " | Timeout " + snapshot.config.requestTimeoutSeconds + "s"));
        lines.add(Text.literal(String.valueOf(Formatting.YELLOW) + "Last Attempt: " + Formatting.WHITE + formatTime(snapshot.state.lastAttemptAtMillis) + Formatting.GRAY + " | Last Success " + formatTime(snapshot.state.lastSuccessAtMillis)));
        lines.add(Text.literal(String.valueOf(Formatting.YELLOW) + "Last Result: " + Formatting.WHITE + snapshot.state.lastGeneratedCount + " team(s)" + Formatting.GRAY + " | Total Generated " + snapshot.state.totalGeneratedCount + Formatting.GRAY + " | Runs " + snapshot.state.totalRunCount));
        lines.add(Text.literal(String.valueOf(Formatting.YELLOW) + "Next Run: " + Formatting.WHITE + formatTime(snapshot.nextRunAtMillis)));
        if (snapshot.state.lastError != null && !snapshot.state.lastError.isBlank()) {
            lines.add(Text.literal(String.valueOf(Formatting.RED) + "Last Error: " + snapshot.state.lastError));
        }
        if (snapshot.state.lastGeneratedTeamIds != null && !snapshot.state.lastGeneratedTeamIds.isEmpty()) {
            lines.add(Text.literal(String.valueOf(Formatting.AQUA) + "Last Teams: " + Formatting.WHITE + String.join(", ", snapshot.state.lastGeneratedTeamIds)));
        }
        lines.add(Text.literal(String.valueOf(Formatting.GRAY) + "Config file: " + CONFIG_PATH));
        return lines;
    }

    public OperationResult triggerManualRun() {
        MinecraftServer currentServer = this.server;
        if (currentServer == null) {
            return OperationResult.failure("Server is not ready.");
        }
        if (!this.validateCanRun(this.config).success) {
            return this.validateCanRun(this.config);
        }
        if (!this.running.compareAndSet(false, true)) {
            return OperationResult.failure("LLM generator is already running.");
        }
        this.startRun(currentServer, "manual");
        return OperationResult.success("Started manual LLM team generation run.");
    }

    public synchronized OperationResult setEnabled(boolean enabled) {
        this.config.enabled = enabled;
        this.saveConfig(this.config);
        if (enabled && this.server != null && this.config.continuousMode) {
            this.tryStartRun(this.server, "enabled");
        }
        return OperationResult.success("LLM generator " + (enabled ? "enabled" : "disabled") + ".");
    }

    public synchronized OperationResult setContinuousMode(boolean enabled) {
        this.config.continuousMode = enabled;
        this.saveConfig(this.config);
        if (enabled && this.server != null && this.config.enabled) {
            this.tryStartRun(this.server, "continuous-mode");
        }
        return OperationResult.success("LLM continuousMode updated to " + this.config.continuousMode + ".");
    }

    public synchronized OperationResult setCooldownSeconds(int cooldownSeconds) {
        this.config.cooldownSeconds = Math.max(5, Math.min(3600, cooldownSeconds));
        this.saveConfig(this.config);
        return OperationResult.success("LLM cooldownSeconds updated to " + this.config.cooldownSeconds + ".");
    }

    public synchronized OperationResult setBaseUrl(String baseUrl) {
        this.config.baseUrl = sanitizeValue(baseUrl);
        this.saveConfig(this.config);
        return OperationResult.success("LLM baseUrl updated.");
    }

    public synchronized OperationResult setModel(String model) {
        this.config.model = sanitizeValue(model);
        this.saveConfig(this.config);
        return OperationResult.success("LLM model updated.");
    }

    public synchronized OperationResult setKeyApi(String keyApi) {
        this.config.keyApi = sanitizeValue(keyApi);
        this.saveConfig(this.config);
        return OperationResult.success("LLM keyApi updated.");
    }

    public synchronized OperationResult clearApiKey() {
        this.config.keyApi = "";
        this.saveConfig(this.config);
        return OperationResult.success("LLM keyApi cleared.");
    }

    public synchronized OperationResult setIntervalHours(int intervalHours) {
        this.config.intervalHours = Math.max(1, intervalHours);
        this.saveConfig(this.config);
        return OperationResult.success("LLM intervalHours updated to " + this.config.intervalHours + ".");
    }

    public synchronized OperationResult setTeamsPerRun(int teamsPerRun) {
        this.config.teamsPerRun = Math.max(1, Math.min(20, teamsPerRun));
        this.saveConfig(this.config);
        return OperationResult.success("LLM teamsPerRun updated to " + this.config.teamsPerRun + ".");
    }

    public synchronized OperationResult setTimeoutSeconds(int timeoutSeconds) {
        this.config.requestTimeoutSeconds = Math.max(5, Math.min(300, timeoutSeconds));
        this.saveConfig(this.config);
        return OperationResult.success("LLM requestTimeoutSeconds updated to " + this.config.requestTimeoutSeconds + ".");
    }

    public synchronized OperationResult setTemperature(double temperature) {
        this.config.temperature = Math.max(0.0, Math.min(2.0, temperature));
        this.saveConfig(this.config);
        return OperationResult.success("LLM temperature updated to " + this.config.temperature + ".");
    }

    public synchronized OperationResult setExtraPrompt(String prompt) {
        this.config.extraPrompt = sanitizeValue(prompt);
        this.saveConfig(this.config);
        return OperationResult.success("LLM extraPrompt updated.");
    }

    public synchronized OperationResult clearExtraPrompt() {
        this.config.extraPrompt = "";
        this.saveConfig(this.config);
        return OperationResult.success("LLM extraPrompt cleared.");
    }

    private OperationResult validateCanRun(LlmConfig currentConfig) {
        if (currentConfig.baseUrl == null || currentConfig.baseUrl.isBlank()) {
            return OperationResult.failure("LLM baseUrl is empty. Set it in llm-config.json or /cobblerank ai set baseurl ...");
        }
        if (currentConfig.model == null || currentConfig.model.isBlank()) {
            return OperationResult.failure("LLM model is empty. Set it in llm-config.json or /cobblerank ai set model ...");
        }
        return OperationResult.success("OK");
    }

    private void tryStartRun(MinecraftServer server, String reason) {
        if (server == null) {
            return;
        }
        if (!this.running.compareAndSet(false, true)) {
            return;
        }
        this.startRun(server, reason);
    }

    private void startRun(MinecraftServer server, String reason) {
        GeneratorState currentState = this.state.copy();
        currentState.lastAttemptAtMillis = System.currentTimeMillis();
        currentState.lastReason = reason;
        currentState.lastError = "";
        this.state = currentState;
        this.saveState(currentState);
        CobblemonChallenge.LOGGER.info("[LLM Bot Teams] Starting generation run: reason={}, model={}, teamsPerRun={}", reason, this.config.model, this.config.teamsPerRun);
        this.executor.submit(() -> this.runGeneration(server, reason));
    }

    private void runGeneration(MinecraftServer server, String reason) {
        LlmConfig snapshotConfig = this.config.copy();
        GeneratorState resultState = this.state.copy();
        int generatedCount = 0;
        ArrayList<String> generatedIds = new ArrayList<>();
        ArrayList<String> errors = new ArrayList<>();
        try {
            List<GenerationTarget> targets = this.resolveTargets(snapshotConfig);
            if (targets.isEmpty()) {
                throw new IllegalStateException("No enabled rank/format targets configured for LLM generation.");
            }
            for (int index = 0; index < snapshotConfig.teamsPerRun; ++index) {
                GenerationTarget target = targets.get(ThreadLocalRandom.current().nextInt(targets.size()));
                JsonObject json = this.requestTeamJson(snapshotConfig, target);
                BotTeam team = this.normalizeAndValidateTeam(json, target, snapshotConfig);
                Path saved = this.saveGeneratedTeam(team, json, target, snapshotConfig);
                generatedIds.add(team.getId());
                generatedCount++;
                CobblemonChallenge.LOGGER.info("[LLM Bot Teams] Generated team id={} rank={} format={} file={}", team.getId(), target.rank().name(), target.format().name(), saved);
            }
            resultState.lastSuccessAtMillis = System.currentTimeMillis();
            resultState.lastGeneratedCount = generatedCount;
            resultState.totalGeneratedCount += generatedCount;
            resultState.totalRunCount += 1;
            resultState.lastGeneratedTeamIds = List.copyOf(generatedIds);
            resultState.lastError = "";
            CobblemonChallenge.LOGGER.info("[LLM Bot Teams] Generation run completed: reason={}, generated={}, ids={}", reason, generatedCount, generatedIds);
        }
        catch (Exception exception) {
            errors.add(exception.getMessage() == null ? exception.getClass().getSimpleName() : exception.getMessage());
            resultState.totalRunCount += 1;
            resultState.lastGeneratedCount = generatedCount;
            resultState.lastGeneratedTeamIds = List.copyOf(generatedIds);
            resultState.lastError = String.join("; ", errors);
            CobblemonChallenge.LOGGER.error("[LLM Bot Teams] Generation run failed during {}", reason, exception);
        }
        finally {
            this.state = resultState;
            this.saveState(resultState);
            this.running.set(false);
            final int generatedCountFinal = generatedCount;
            server.execute(() -> {
                if (generatedCountFinal > 0) {
                    BotTeamValidationReport report = BotTeamService.INSTANCE.reload();
                    CobblemonChallenge.LOGGER.info("Reloaded bot team pool after LLM generation: {} valid, {} invalid.", report.getValidCount(), report.getInvalidCount());
                }
            });
        }
    }

    private List<GenerationTarget> resolveTargets(LlmConfig config) {
        EnumSet<CombatRank> ranks = EnumSet.noneOf(CombatRank.class);
        for (String rawRank : config.generateRanks) {
            try {
                ranks.add(CombatRank.valueOf(rawRank.trim().toUpperCase(Locale.ROOT)));
            }
            catch (Exception ignored) {
            }
        }
        if (ranks.isEmpty()) {
            ranks.addAll(EnumSet.allOf(CombatRank.class));
        }
        ArrayList<ChallengeFormat> formats = new ArrayList<>();
        for (String rawFormat : config.generateFormats) {
            ChallengeFormat format = parseFormat(rawFormat);
            if (format != null) {
                formats.add(format);
            }
        }
        if (formats.isEmpty()) {
            formats.addAll(List.of(
                ChallengeFormat.STANDARD_1V1,
                ChallengeFormat.STANDARD_2V2,
                ChallengeFormat.STANDARD_3V3,
                ChallengeFormat.STANDARD_4V4,
                ChallengeFormat.STANDARD_5V5,
                ChallengeFormat.STANDARD_6V6,
                ChallengeFormat.STANDARD_DOUBLES_1v1,
                ChallengeFormat.STANDARD_DOUBLES_2v2,
                ChallengeFormat.STANDARD_DOUBLES_3v3,
                ChallengeFormat.STANDARD_DOUBLES_4v4,
                ChallengeFormat.STANDARD_DOUBLES_5V5,
                ChallengeFormat.STANDARD_DOUBLES_6V6
            ));
        }
        ArrayList<GenerationTarget> targets = new ArrayList<>();
        for (CombatRank rank : ranks) {
            for (ChallengeFormat format : formats) {
                targets.add(new GenerationTarget(rank, format));
            }
        }
        return targets;
    }

    private JsonObject requestTeamJson(LlmConfig config, GenerationTarget target) throws IOException, InterruptedException {
        String style = this.randomStyle(target.format());
        String userPrompt = this.buildUserPrompt(config, target, style);
        JsonObject payload = new JsonObject();
        payload.addProperty("model", config.model);
        payload.addProperty("temperature", config.temperature);
        JsonArray messages = new JsonArray();
        JsonObject system = new JsonObject();
        system.addProperty("role", "system");
        system.addProperty("content", SYSTEM_PROMPT);
        messages.add(system);
        JsonObject user = new JsonObject();
        user.addProperty("role", "user");
        user.addProperty("content", userPrompt);
        messages.add(user);
        payload.add("messages", messages);
        if (config.useJsonResponseFormat) {
            JsonObject responseFormat = new JsonObject();
            responseFormat.addProperty("type", "json_object");
            payload.add("response_format", responseFormat);
        }
        HttpRequest.Builder requestBuilder = HttpRequest.newBuilder(URI.create(resolveChatCompletionsUrl(config.baseUrl)))
            .timeout(Duration.ofSeconds(config.requestTimeoutSeconds))
            .header("Content-Type", "application/json");
        if (config.keyApi != null && !config.keyApi.isBlank()) {
            requestBuilder.header(DEFAULT_API_KEY_HEADER, DEFAULT_API_KEY_PREFIX + config.keyApi);
        }
        HttpRequest request = requestBuilder.POST(HttpRequest.BodyPublishers.ofString(GSON.toJson(payload), StandardCharsets.UTF_8)).build();
        HttpResponse<String> response = this.httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new IllegalStateException("LLM request failed with HTTP " + response.statusCode() + ": " + response.body());
        }
        String content = this.extractAssistantContent(response.body());
        if (content == null || content.isBlank()) {
            throw new IllegalStateException("LLM response did not contain assistant content.");
        }
        String normalized = stripCodeFence(content);
        JsonElement parsed = JsonParser.parseString(normalized);
        if (!parsed.isJsonObject()) {
            throw new IllegalStateException("LLM response content was not a JSON object.");
        }
        return parsed.getAsJsonObject();
    }

    private BotTeam normalizeAndValidateTeam(JsonObject json, GenerationTarget target, LlmConfig config) {
        JsonObject normalized = json.deepCopy();
        normalized.addProperty("rank", target.rank().name());
        normalized.addProperty("format", target.format().name());
        if (!normalized.has("competitive")) {
            normalized.addProperty("competitive", true);
        }
        normalized.addProperty("estimatedStrength", normalizeEstimatedStrength(target.rank(), readIntValue(normalized.get("estimatedStrength"), defaultStrength(target.rank()))));
        normalized.addProperty("difficultyWeight", normalizeDifficultyWeight(target.rank(), readIntValue(normalized.get("difficultyWeight"), defaultWeight(target.rank()))));
        normalized.addProperty("minDifficultyMode", normalizeDifficultyMode(normalized.get("minDifficultyMode"), target.rank()));
        normalizeStringList(normalized, "strategyTags", List.of(target.rank().name().toLowerCase(Locale.ROOT), target.format().name().toLowerCase(Locale.ROOT)));
        normalizeStringList(normalized, "preferredLeadTags", List.of("lead", "pivot"));
        normalizeWinPlan(normalized);
        normalizeAiPlan(normalized, target);
        if (!normalized.has("id") || normalized.get("id").getAsString().isBlank()) {
            normalized.addProperty("id", this.generatedTeamId(target.rank(), target.format()));
        }
        if (normalized.has("pokemon") && normalized.get("pokemon").isJsonArray()) {
            JsonArray original = normalized.getAsJsonArray("pokemon");
            JsonArray trimmed = new JsonArray();
            for (int i = 0; i < Math.min(original.size(), target.format().getTotalPokemonSelected()); ++i) {
                trimmed.add(original.get(i));
            }
            normalized.add("pokemon", trimmed);
        }
        BotTeam team = GSON.fromJson(normalized, BotTeam.class);
        team.setBattleGroup(target.format().name().contains("_DOUBLES_") ? BotTeam.BattleGroup.DOUBLES : BotTeam.BattleGroup.SINGLES);
        List<String> errors = this.validator.validate(team, BotTeamService.INSTANCE.getConfig(), team.getBattleGroup());
        if (!errors.isEmpty()) {
            throw new IllegalStateException("Generated team invalid: " + String.join("; ", errors));
        }
        return team;
    }

    private static int readIntValue(JsonElement element, int fallback) {
        if (element == null || element.isJsonNull()) {
            return fallback;
        }
        try {
            if (element.isJsonPrimitive()) {
                if (element.getAsJsonPrimitive().isNumber()) {
                    return Math.round(element.getAsFloat());
                }
                if (element.getAsJsonPrimitive().isString()) {
                    return Math.round(Float.parseFloat(element.getAsString().trim()));
                }
            }
        }
        catch (Exception ignored) {
        }
        return fallback;
    }

    private static int normalizeEstimatedStrength(CombatRank rank, int value) {
        int clamped = Math.max(0, Math.min(100, value));
        return Math.max(defaultStrength(rank), clamped);
    }

    private static int normalizeDifficultyWeight(CombatRank rank, int value) {
        int safe = Math.max(1, value);
        return Math.max(defaultWeight(rank), safe);
    }

    private static String normalizeDifficultyMode(JsonElement element, CombatRank rank) {
        String fallback = defaultMinDifficultyMode(rank);
        if (element == null || element.isJsonNull()) {
            return fallback;
        }
        try {
            if (element.isJsonPrimitive()) {
                if (element.getAsJsonPrimitive().isNumber()) {
                    return switch (element.getAsInt()) {
                        case 1 -> "EASY";
                        case 2 -> "NORMAL";
                        case 3 -> "HARD";
                        case 4 -> "ALWAYS_HARD";
                        default -> fallback;
                    };
                }
                String value = element.getAsString().trim().toUpperCase(Locale.ROOT);
                if (value.equals("EASY") || value.equals("NORMAL") || value.equals("HARD") || value.equals("ALWAYS_HARD")) {
                    return value;
                }
            }
        }
        catch (Exception ignored) {
        }
        return fallback;
    }

    private static String defaultMinDifficultyMode(CombatRank rank) {
        return rank.ordinal() >= CombatRank.DIAMOND.ordinal() ? "HARD" : "NORMAL";
    }

    private static void normalizeStringList(JsonObject root, String key, List<String> fallback) {
        JsonArray normalized = new JsonArray();
        JsonElement raw = root.get(key);
        if (raw != null && raw.isJsonArray()) {
            for (JsonElement item : raw.getAsJsonArray()) {
                if (item != null && item.isJsonPrimitive() && item.getAsJsonPrimitive().isString()) {
                    String value = item.getAsString().trim();
                    if (!value.isBlank()) {
                        normalized.add(value);
                    }
                }
            }
        }
        if (normalized.isEmpty()) {
            for (String value : fallback) {
                normalized.add(value);
            }
        }
        root.add(key, normalized);
    }

    private static void normalizeWinPlan(JsonObject root) {
        JsonElement raw = root.get("winPlan");
        JsonObject plan = new JsonObject();
        if (raw != null && raw.isJsonObject()) {
            JsonObject source = raw.getAsJsonObject();
            plan.addProperty("primary", readStringValue(source.get("primary"), "Play for tempo, preserve the cleaner, and close the game safely."));
            plan.add("earlyGame", normalizeStringArray(source.get("earlyGame"), List.of("scout", "gain_position")));
            plan.add("midGame", normalizeStringArray(source.get("midGame"), List.of("pivot", "wall_break")));
            plan.add("lateGame", normalizeStringArray(source.get("lateGame"), List.of("cleanup", "secure_ko")));
        } else {
            String primary = readStringValue(raw, "Play for tempo, preserve the cleaner, and close the game safely.");
            plan.addProperty("primary", primary);
            plan.add("earlyGame", normalizeStringArray(null, List.of("scout", "gain_position")));
            plan.add("midGame", normalizeStringArray(null, List.of("pivot", "wall_break")));
            plan.add("lateGame", normalizeStringArray(null, List.of("cleanup", "secure_ko")));
        }
        root.add("winPlan", plan);
    }

    private static void normalizeAiPlan(JsonObject root, GenerationTarget target) {
        JsonElement raw = root.get("aiPlan");
        JsonObject plan = new JsonObject();
        String defaultArchetype = target.format().name().contains("_DOUBLES_") ? "DOUBLES_BALANCE" : "SINGLES_BALANCE";
        String defaultBattleStyle = target.rank().ordinal() >= CombatRank.DIAMOND.ordinal() ? "AGGRESSIVE" : "TEMPO";
        if (raw != null && raw.isJsonObject()) {
            JsonObject source = raw.getAsJsonObject();
            plan.addProperty("archetype", readStringValue(source.get("archetype"), defaultArchetype));
            plan.addProperty("battleStyle", readStringValue(source.get("battleStyle"), defaultBattleStyle));
            plan.add("openerTags", normalizeStringArray(source.get("openerTags"), List.of("lead", "pivot")));
            plan.add("earlyTurnPriorities", normalizeStringArray(source.get("earlyTurnPriorities"), List.of("gain_position", "safe_pressure")));
            plan.add("midGamePriorities", normalizeStringArray(source.get("midGamePriorities"), List.of("pivot", "wall_break")));
            plan.add("lateGamePriorities", normalizeStringArray(source.get("lateGamePriorities"), List.of("preserve_win_condition", "cleanup")));
            plan.add("preserveRoles", normalizeStringArray(source.get("preserveRoles"), List.of("win_condition")));
            plan.add("moveRules", normalizeMoveRules(source.get("moveRules")));
            plan.add("targetRules", normalizeTargetRules(source.get("targetRules"), target.format().name().contains("_DOUBLES_")));
            plan.add("switchRules", normalizeSwitchRules(source.get("switchRules")));
            plan.add("protectRules", normalizeProtectRules(source.get("protectRules"), target.format().name().contains("_DOUBLES_")));
        } else {
            plan.addProperty("archetype", defaultArchetype);
            plan.addProperty("battleStyle", defaultBattleStyle);
            plan.add("openerTags", normalizeStringArray(null, List.of("lead", "pivot")));
            plan.add("earlyTurnPriorities", normalizeStringArray(null, List.of("gain_position", "safe_pressure")));
            plan.add("midGamePriorities", normalizeStringArray(null, List.of("pivot", "wall_break")));
            plan.add("lateGamePriorities", normalizeStringArray(null, List.of("preserve_win_condition", "cleanup")));
            plan.add("preserveRoles", normalizeStringArray(null, List.of("win_condition")));
            plan.add("moveRules", normalizeMoveRules(null));
            plan.add("targetRules", normalizeTargetRules(null, target.format().name().contains("_DOUBLES_")));
            plan.add("switchRules", normalizeSwitchRules(null));
            plan.add("protectRules", normalizeProtectRules(null, target.format().name().contains("_DOUBLES_")));
        }
        root.add("aiPlan", plan);
    }

    private static JsonObject normalizeMoveRules(JsonElement raw) {
        JsonObject out = new JsonObject();
        JsonObject source = raw != null && raw.isJsonObject() ? raw.getAsJsonObject() : null;
        out.add("moveWeights", source != null && source.get("moveWeights") != null && source.get("moveWeights").isJsonObject() ? source.getAsJsonObject("moveWeights") : new JsonObject());
        out.add("earlySetupMoves", normalizeStringArray(source == null ? null : source.get("earlySetupMoves"), List.of()));
        out.add("spreadMoves", normalizeStringArray(source == null ? null : source.get("spreadMoves"), List.of()));
        out.add("priorityMoves", normalizeStringArray(source == null ? null : source.get("priorityMoves"), List.of()));
        return out;
    }

    private static JsonObject normalizeTargetRules(JsonElement raw, boolean doubles) {
        JsonObject out = new JsonObject();
        JsonObject source = raw != null && raw.isJsonObject() ? raw.getAsJsonObject() : null;
        out.addProperty("preferKoTarget", readBooleanValue(source == null ? null : source.get("preferKoTarget"), true));
        out.addProperty("preferLowHpTarget", readBooleanValue(source == null ? null : source.get("preferLowHpTarget"), true));
        out.addProperty("focusFireInDoubles", readBooleanValue(source == null ? null : source.get("focusFireInDoubles"), doubles));
        out.addProperty("avoidImmuneTargets", readBooleanValue(source == null ? null : source.get("avoidImmuneTargets"), true));
        return out;
    }

    private static JsonObject normalizeSwitchRules(JsonElement raw) {
        JsonObject out = new JsonObject();
        JsonObject source = raw != null && raw.isJsonObject() ? raw.getAsJsonObject() : null;
        out.addProperty("allowStrategicSwitching", readBooleanValue(source == null ? null : source.get("allowStrategicSwitching"), true));
        out.addProperty("switchOutBelowHpPercent", clampPercent(readIntValue(source == null ? null : source.get("switchOutBelowHpPercent"), 25)));
        out.addProperty("preserveBelowHpPercent", clampPercent(readIntValue(source == null ? null : source.get("preserveBelowHpPercent"), 35)));
        out.add("switchOutTags", normalizeStringArray(source == null ? null : source.get("switchOutTags"), List.of("bad_matchup", "threatened")));
        return out;
    }

    private static JsonObject normalizeProtectRules(JsonElement raw, boolean doubles) {
        JsonObject out = new JsonObject();
        JsonObject source = raw != null && raw.isJsonObject() ? raw.getAsJsonObject() : null;
        out.addProperty("useProtectInDoubles", readBooleanValue(source == null ? null : source.get("useProtectInDoubles"), doubles));
        out.addProperty("protectBelowHpPercent", clampPercent(readIntValue(source == null ? null : source.get("protectBelowHpPercent"), doubles ? 35 : 20)));
        out.addProperty("protectKeySetupPartner", readBooleanValue(source == null ? null : source.get("protectKeySetupPartner"), doubles));
        out.addProperty("punishExpectedDoubleTarget", readBooleanValue(source == null ? null : source.get("punishExpectedDoubleTarget"), doubles));
        return out;
    }

    private static JsonArray normalizeStringArray(JsonElement raw, List<String> fallback) {
        JsonArray out = new JsonArray();
        if (raw != null && raw.isJsonArray()) {
            for (JsonElement item : raw.getAsJsonArray()) {
                String value = readStringValue(item, "");
                if (!value.isBlank()) {
                    out.add(value);
                }
            }
        }
        if (out.isEmpty()) {
            for (String value : fallback) {
                out.add(value);
            }
        }
        return out;
    }

    private static boolean readBooleanValue(JsonElement raw, boolean fallback) {
        if (raw == null || raw.isJsonNull()) {
            return fallback;
        }
        try {
            if (raw.isJsonPrimitive()) {
                if (raw.getAsJsonPrimitive().isBoolean()) {
                    return raw.getAsBoolean();
                }
                if (raw.getAsJsonPrimitive().isString()) {
                    String value = raw.getAsString().trim().toLowerCase(Locale.ROOT);
                    if (value.equals("true")) {
                        return true;
                    }
                    if (value.equals("false")) {
                        return false;
                    }
                }
            }
        }
        catch (Exception ignored) {
        }
        return fallback;
    }

    private static String readStringValue(JsonElement raw, String fallback) {
        if (raw == null || raw.isJsonNull()) {
            return fallback;
        }
        try {
            if (raw.isJsonPrimitive()) {
                String value = raw.getAsString().trim();
                return value.isBlank() ? fallback : value;
            }
        }
        catch (Exception ignored) {
        }
        return fallback;
    }

    private static int clampPercent(int value) {
        return Math.max(0, Math.min(100, value));
    }

    private Path saveGeneratedTeam(BotTeam team, JsonObject json, GenerationTarget target, LlmConfig config) throws IOException {
        String group = target.format().name().contains("_DOUBLES_") ? "doubles" : "singles";
        Path folder = TEAMS_ROOT.resolve(group).resolve(target.rank().name().toLowerCase(Locale.ROOT));
        Files.createDirectories(folder);
        String teamId = Objects.requireNonNullElse(team.getId(), this.generatedTeamId(target.rank(), target.format()));
        Path file = folder.resolve(teamId + ".json");
        Files.writeString(file, GSON.toJson(json), StandardCharsets.UTF_8);
        this.trimGeneratedFiles(folder, GENERATED_TEAM_BUCKET_LIMIT);
        return file;
    }

    private void trimGeneratedFiles(Path folder, int maxStoredGeneratedTeamsPerBucket) {
        if (maxStoredGeneratedTeamsPerBucket <= 0) {
            return;
        }
        try {
            List<Path> generatedFiles = Files.list(folder)
                .filter(path -> path.getFileName().toString().startsWith(GENERATED_PREFIX))
                .filter(path -> path.getFileName().toString().endsWith(".json"))
                .sorted(Comparator.comparingLong(this::lastModified).reversed())
                .toList();
            for (int index = maxStoredGeneratedTeamsPerBucket; index < generatedFiles.size(); ++index) {
                Path removed = generatedFiles.get(index);
                Files.deleteIfExists(removed);
                CobblemonChallenge.LOGGER.info("[LLM Bot Teams] Removed old generated team file to keep cap {}: {}", maxStoredGeneratedTeamsPerBucket, removed);
            }
        }
        catch (Exception exception) {
            CobblemonChallenge.LOGGER.warn("Failed to trim generated AI team files in {}", folder, exception);
        }
    }

    private long lastModified(Path path) {
        try {
            return Files.getLastModifiedTime(path).toMillis();
        }
        catch (IOException exception) {
            return 0L;
        }
    }

    private String buildUserPrompt(LlmConfig config, GenerationTarget target, String style) {
        int pokemonCount = target.format().getTotalPokemonSelected();
        StringBuilder prompt = new StringBuilder();
        prompt.append("Create one unique Cobblemon Rank bot team JSON.\n");
        prompt.append("Required rank: ").append(target.rank().name()).append('\n');
        prompt.append("Required format: ").append(target.format().name()).append('\n');
        prompt.append("Required Pokemon count: ").append(pokemonCount).append('\n');
        prompt.append("Requested style: ").append(style).append('\n');
        prompt.append("Make the team competitive and coherent for that rank.\n");
        prompt.append("Do not use illegal merged species-form names.\n");
        prompt.append("Return exactly one JSON object.\n");
        if (config.extraPrompt != null && !config.extraPrompt.isBlank()) {
            prompt.append("Extra constraints:\n").append(config.extraPrompt).append('\n');
        }
        return prompt.toString();
    }

    private String randomStyle(ChallengeFormat format) {
        List<String> styles = format.name().contains("_DOUBLES_") ? DEFAULT_DOUBLES_STYLES : DEFAULT_SINGLES_STYLES;
        return styles.get(ThreadLocalRandom.current().nextInt(styles.size()));
    }

    private static String extractAssistantContent(String responseBody) {
        JsonElement root = JsonParser.parseString(responseBody);
        if (!root.isJsonObject()) {
            return responseBody;
        }
        JsonObject object = root.getAsJsonObject();
        if (object.has("choices") && object.get("choices").isJsonArray()) {
            JsonArray choices = object.getAsJsonArray("choices");
            if (!choices.isEmpty() && choices.get(0).isJsonObject()) {
                JsonObject first = choices.get(0).getAsJsonObject();
                if (first.has("message") && first.get("message").isJsonObject()) {
                    JsonObject message = first.getAsJsonObject("message");
                    return readContent(message.get("content"));
                }
            }
        }
        if (object.has("output") && object.get("output").isJsonArray()) {
            JsonArray output = object.getAsJsonArray("output");
            for (JsonElement item : output) {
                if (!item.isJsonObject()) {
                    continue;
                }
                JsonObject obj = item.getAsJsonObject();
                if (!obj.has("content") || !obj.get("content").isJsonArray()) {
                    continue;
                }
                for (JsonElement content : obj.getAsJsonArray("content")) {
                    if (content.isJsonObject()) {
                        JsonObject contentObject = content.getAsJsonObject();
                        if (contentObject.has("text")) {
                            return contentObject.get("text").getAsString();
                        }
                    }
                }
            }
        }
        return responseBody;
    }

    private static String readContent(JsonElement contentElement) {
        if (contentElement == null || contentElement.isJsonNull()) {
            return null;
        }
        if (contentElement.isJsonPrimitive()) {
            return contentElement.getAsString();
        }
        if (contentElement.isJsonArray()) {
            StringBuilder out = new StringBuilder();
            for (JsonElement element : contentElement.getAsJsonArray()) {
                if (!element.isJsonObject()) {
                    continue;
                }
                JsonObject object = element.getAsJsonObject();
                if (object.has("text")) {
                    out.append(object.get("text").getAsString());
                }
            }
            return out.toString();
        }
        return contentElement.toString();
    }

    private static String stripCodeFence(String value) {
        String trimmed = value.trim();
        if (!trimmed.startsWith("```")) {
            return trimmed;
        }
        int firstNewline = trimmed.indexOf('\n');
        if (firstNewline < 0) {
            return trimmed.replace("```", "").trim();
        }
        String body = trimmed.substring(firstNewline + 1);
        int fence = body.lastIndexOf("```");
        return fence >= 0 ? body.substring(0, fence).trim() : body.trim();
    }

    private static String sanitizeValue(String value) {
        return value == null ? "" : value.trim();
    }

    private static String resolveChatCompletionsUrl(String baseUrl) {
        String sanitized = sanitizeValue(baseUrl);
        if (sanitized.endsWith("/v1/chat/completions") || sanitized.endsWith("/chat/completions")) {
            return sanitized;
        }
        if (sanitized.endsWith("/v1")) {
            return sanitized + "/chat/completions";
        }
        if (sanitized.endsWith("/")) {
            return sanitized + "v1/chat/completions";
        }
        return sanitized + "/v1/chat/completions";
    }

    private static String formatTime(long millis) {
        if (millis <= 0L) {
            return "never";
        }
        return FILE_TIME.format(Instant.ofEpochMilli(millis));
    }

    private static ChallengeFormat parseFormat(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        for (ChallengeFormat format : ChallengeFormat.values()) {
            if (format.name().equalsIgnoreCase(value.trim())) {
                return format;
            }
        }
        return null;
    }

    private static int defaultStrength(CombatRank rank) {
        return switch (rank) {
            case BRONZE -> 42;
            case SILVER -> 54;
            case GOLD -> 68;
            case PLATINUM -> 76;
            case DIAMOND -> 84;
            case MASTER -> 90;
            case LEGEND -> 96;
        };
    }

    private static int defaultWeight(CombatRank rank) {
        return switch (rank) {
            case BRONZE -> 45;
            case SILVER -> 60;
            case GOLD -> 80;
            case PLATINUM -> 95;
            case DIAMOND -> 110;
            case MASTER -> 125;
            case LEGEND -> 140;
        };
    }

    private String generatedTeamId(CombatRank rank, ChallengeFormat format) {
        String time = FILE_TIME.format(Instant.now()).toLowerCase(Locale.ROOT);
        String random = Integer.toHexString(ThreadLocalRandom.current().nextInt(0x1000, 0xFFFF));
        return GENERATED_PREFIX + rank.name().toLowerCase(Locale.ROOT) + "-" + format.name().toLowerCase(Locale.ROOT).replace('_', '-') + "-" + time + "-" + random;
    }

    private synchronized LlmConfig loadConfig() {
        try {
            Files.createDirectories(ROOT);
            if (Files.notExists(CONFIG_PATH)) {
                LlmConfig defaults = LlmConfig.defaults();
                this.saveConfig(defaults);
                return defaults;
            }
            LlmConfig loaded = GSON.fromJson(Files.readString(CONFIG_PATH), LlmConfig.class);
            if (loaded == null) {
                loaded = LlmConfig.defaults();
            }
            loaded.sanitize();
            this.saveConfig(loaded);
            return loaded;
        }
        catch (Exception exception) {
            CobblemonChallenge.LOGGER.error("Failed to load bot LLM config, using defaults.", exception);
            return LlmConfig.defaults();
        }
    }

    private synchronized void saveConfig(LlmConfig config) {
        try {
            Files.createDirectories(ROOT);
            Files.writeString(CONFIG_PATH, GSON.toJson(config), StandardCharsets.UTF_8);
        }
        catch (Exception exception) {
            CobblemonChallenge.LOGGER.error("Failed to save bot LLM config.", exception);
        }
    }

    private synchronized GeneratorState loadState() {
        try {
            Files.createDirectories(ROOT);
            if (Files.notExists(STATE_PATH)) {
                GeneratorState defaults = new GeneratorState();
                this.saveState(defaults);
                return defaults;
            }
            GeneratorState loaded = GSON.fromJson(Files.readString(STATE_PATH), GeneratorState.class);
            return loaded == null ? new GeneratorState() : loaded;
        }
        catch (Exception exception) {
            CobblemonChallenge.LOGGER.error("Failed to load bot LLM generator state.", exception);
            return new GeneratorState();
        }
    }

    private synchronized void saveState(GeneratorState state) {
        try {
            Files.createDirectories(ROOT);
            Files.writeString(STATE_PATH, GSON.toJson(state), StandardCharsets.UTF_8);
        }
        catch (Exception exception) {
            CobblemonChallenge.LOGGER.error("Failed to save bot LLM generator state.", exception);
        }
    }

    private record GenerationTarget(CombatRank rank, ChallengeFormat format) {
    }

    public record OperationResult(boolean success, String message) {
        public static OperationResult success(String message) {
            return new OperationResult(true, message);
        }

        public static OperationResult failure(String message) {
            return new OperationResult(false, message);
        }
    }

    public record StatusSnapshot(
        LlmConfig config,
        GeneratorState state,
        boolean running,
        long nextRunAtMillis
    ) {
        public String maskedApiKey() {
            if (this.config.keyApi == null || this.config.keyApi.isBlank()) {
                return "(empty)";
            }
            if (this.config.keyApi.length() <= 4) {
                return "****";
            }
            return "****" + this.config.keyApi.substring(this.config.keyApi.length() - 4);
        }
    }

    public static final class LlmConfig {
        private boolean enabled = true;
        @SerializedName(value = "baseUrl", alternate = {"apiUrl"})
        private String baseUrl = "";
        @SerializedName(value = "keyApi", alternate = {"apiKey"})
        private String keyApi = "";
        private String model = "";
        private boolean continuousMode = true;
        private int cooldownSeconds = 15;
        private int intervalHours = 4;
        private int teamsPerRun = 2;
        private int requestTimeoutSeconds = 45;
        private int maxStoredGeneratedTeamsPerBucket = GENERATED_TEAM_BUCKET_LIMIT;
        private double temperature = 0.9;
        private boolean useJsonResponseFormat = true;
        private String extraPrompt = "";
        private List<String> generateRanks = new ArrayList<>(List.of("BRONZE", "SILVER", "GOLD", "PLATINUM", "DIAMOND", "MASTER", "LEGEND"));
        private List<String> generateFormats = new ArrayList<>(List.of(
            "STANDARD_1V1",
            "STANDARD_2V2",
            "STANDARD_3V3",
            "STANDARD_4V4",
            "STANDARD_5V5",
            "STANDARD_6V6",
            "STANDARD_DOUBLES_1v1",
            "STANDARD_DOUBLES_2v2",
            "STANDARD_DOUBLES_3v3",
            "STANDARD_DOUBLES_4v4",
            "STANDARD_DOUBLES_5V5",
            "STANDARD_DOUBLES_6V6"
        ));

        public static LlmConfig defaults() {
            LlmConfig defaults = new LlmConfig();
            defaults.sanitize();
            return defaults;
        }

        public LlmConfig copy() {
            LlmConfig copy = GSON.fromJson(GSON.toJson(this), LlmConfig.class);
            return copy == null ? defaults() : copy.sanitize();
        }

        private LlmConfig sanitize() {
            this.baseUrl = sanitizeValue(this.baseUrl);
            this.keyApi = sanitizeValue(this.keyApi);
            this.model = sanitizeValue(this.model);
            this.cooldownSeconds = Math.max(5, Math.min(3600, this.cooldownSeconds));
            this.intervalHours = Math.max(1, this.intervalHours);
            this.teamsPerRun = Math.max(1, Math.min(20, this.teamsPerRun));
            this.requestTimeoutSeconds = Math.max(5, Math.min(300, this.requestTimeoutSeconds));
            this.maxStoredGeneratedTeamsPerBucket = GENERATED_TEAM_BUCKET_LIMIT;
            this.temperature = Math.max(0.0, Math.min(2.0, this.temperature));
            this.extraPrompt = sanitizeValue(this.extraPrompt);
            if (this.generateRanks == null || this.generateRanks.isEmpty()) {
                this.generateRanks = new ArrayList<>(List.of("BRONZE", "SILVER", "GOLD", "PLATINUM", "DIAMOND", "MASTER", "LEGEND"));
            }
            if (this.generateFormats == null || this.generateFormats.isEmpty()) {
                this.generateFormats = new ArrayList<>(List.of(
                    "STANDARD_1V1",
                    "STANDARD_2V2",
                    "STANDARD_3V3",
                    "STANDARD_4V4",
                    "STANDARD_5V5",
                    "STANDARD_6V6",
                    "STANDARD_DOUBLES_1v1",
                    "STANDARD_DOUBLES_2v2",
                    "STANDARD_DOUBLES_3v3",
                    "STANDARD_DOUBLES_4v4",
                    "STANDARD_DOUBLES_5V5",
                    "STANDARD_DOUBLES_6V6"
                ));
            }
            return this;
        }
    }

    public static final class GeneratorState {
        private long lastAttemptAtMillis;
        private long lastSuccessAtMillis;
        private int totalRunCount;
        private int totalGeneratedCount;
        private int lastGeneratedCount;
        private String lastReason = "";
        private String lastError = "";
        private List<String> lastGeneratedTeamIds = List.of();

        public GeneratorState copy() {
            GeneratorState copy = GSON.fromJson(GSON.toJson(this), GeneratorState.class);
            return copy == null ? new GeneratorState() : copy;
        }
    }
}
