package com.turtlehoarder.cobblemonchallenge.common.matchmaking;

import com.cobblemon.mod.common.api.pokemon.PokemonProperties;
import com.cobblemon.mod.common.api.npc.NPCClasses;
import com.cobblemon.mod.common.api.storage.party.NPCPartyStore;
import com.cobblemon.mod.common.entity.npc.NPCEntity;
import com.cobblemon.mod.common.pokemon.FormData;
import com.cobblemon.mod.common.pokemon.Pokemon;
import com.turtlehoarder.cobblemonchallenge.common.CobblemonChallenge;
import com.turtlehoarder.cobblemonchallenge.common.battle.ChallengeBattleBuilder;
import com.turtlehoarder.cobblemonchallenge.common.battle.ChallengeBuilderException;
import com.turtlehoarder.cobblemonchallenge.common.battle.ChallengeFormat;
import com.turtlehoarder.cobblemonchallenge.common.command.ChallengeCommand;
import com.turtlehoarder.cobblemonchallenge.common.gui.BotLeadPokemonSelectionSession;
import com.turtlehoarder.cobblemonchallenge.common.rank.BattleQueueType;
import com.turtlehoarder.cobblemonchallenge.common.rank.CombatRank;
import com.turtlehoarder.cobblemonchallenge.common.rank.CombatRankConfig;
import com.turtlehoarder.cobblemonchallenge.common.rank.CombatRankManager;
import com.turtlehoarder.cobblemonchallenge.common.rank.bots.BotPokemonSpec;
import com.turtlehoarder.cobblemonchallenge.common.rank.bots.BotTeam;
import com.turtlehoarder.cobblemonchallenge.common.rank.bots.BotTeamSelectionContext;
import com.turtlehoarder.cobblemonchallenge.common.rank.bots.BotTeamSelectionResult;
import com.turtlehoarder.cobblemonchallenge.common.rank.bots.BotTeamService;
import com.turtlehoarder.cobblemonchallenge.common.rank.bots.BotTeamStrategyPlanner;
import com.turtlehoarder.cobblemonchallenge.common.util.ChallengeUtil;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.world.World;

public class RankedBotMatchManager {
    public static final RankedBotMatchManager INSTANCE = new RankedBotMatchManager();
    private final Map<UUID, BotLeadPokemonSelectionSession> activeSelections = new ConcurrentHashMap<UUID, BotLeadPokemonSelectionSession>();
    private final Map<UUID, NPCEntity> activeBotEntities = new ConcurrentHashMap<UUID, NPCEntity>();
    private final Set<String> missingTeamWarnings = ConcurrentHashMap.newKeySet();
    private static final double OPPONENT_SPAWN_DISTANCE = 15.0;
    private static final String[] TRAINER_BASE_NAMES = new String[] {
        "Alex", "Minh", "Kuro", "Kai", "TuanAnh", "Red", "Blue", "Zane", "Noctis", "Kenji",
        "Mira", "Luna", "Shadow", "Huy", "Dango", "Linh", "Bao", "Rin", "Nora", "Sora",
        "Khoa", "Vy", "Duy", "Aria", "Nova", "Pixel", "Tess", "Ren", "Milo", "Iris"
    };
    private static final String[] TRAINER_SECONDARY_NAMES = new String[] {
        "VN", "MC", "Craft", "Pixel", "Kai", "Nova", "Fox", "Blue", "Red", "Moon",
        "Star", "Ace", "PvP", "Noir", "Storm", "Cloud", "Night", "Zero"
    };

    private RankedBotMatchManager() {
    }

    public BotStartResult startDirectBotBattle(ServerPlayerEntity player, CombatRank rank, ChallengeFormat format, int level, boolean preview) {
        if (player == null) {
            return BotStartResult.failure("Only players can start a trainer test.");
        }
        if (format == null) {
            return BotStartResult.failure("Missing battle format.");
        }
        if (ChallengeUtil.isPlayerInAnyBattle(player)) {
            return BotStartResult.failure("Cannot start trainer test while in battle.");
        }
        CombatRank safeRank = rank == null ? CombatRankManager.INSTANCE.getRankForQueue(player, format) : rank;
        CombatRankConfig rankConfig = CombatRankManager.INSTANCE.getConfig();
        if (rankConfig == null || !rankConfig.isEnabled()) {
            return BotStartResult.failure("Combat Rank is disabled or not initialized.");
        }
        CombatRankConfig.BotFallbackConfig botConfig = rankConfig.getBotFallbackConfig();
        BotTeamService.TeamPoolConfig teamConfig = BotTeamService.INSTANCE.getConfig();
        BotTeamSelectionResult selection = BotTeamService.INSTANCE.selectTeam(new BotTeamSelectionContext(
            safeRank,
            format.name(),
            "ALWAYS_HARD",
            teamConfig.competitiveOnlyByDefault(),
            teamConfig.minStrength(safeRank),
            List.of()
        ));
        if (!selection.success()) {
            this.warnMissingTeam(safeRank, format);
            return BotStartResult.failure(selection.reason());
        }
        BotTeam team = selection.team();
        if (team.getPokemon().size() < format.getTotalPokemonSelected()) {
            this.warnMissingTeam(safeRank, format);
            return BotStartResult.failure("Selected bot team does not contain enough Pokemon for " + format.name() + ".");
        }
        BotChallengeRequest request = new BotChallengeRequest(
            UUID.randomUUID().toString().replace("-", ""),
            player,
            Math.max(1, level),
            preview,
            format,
            BattleQueueType.RANKED,
            safeRank,
            CombatRankManager.INSTANCE.getEloForQueue(player, format),
            this.randomTrainerName(),
            team,
            botConfig.getAiSkill(safeRank),
            botConfig.getEloWinMultiplier(),
            botConfig.getEloLossMultiplier(),
            System.currentTimeMillis()
        );
        if (!this.prepareBotEntity(request, (ServerWorld)player.getWorld())) {
            return BotStartResult.failure("Could not prepare bot entity or bot party. Check bot team species/moves/items.");
        }
        MatchmakingManager.INSTANCE.removeFromQueue(player.getUuid());
        boolean scheduled = ArenaMatchManager.INSTANCE.scheduleBotMatch(request);
        if (!scheduled) {
            this.discardBot(request);
            return BotStartResult.failure("Unable to schedule match. Check arena/server state.");
        }
        player.sendMessage((Text)Text.literal((String)(String.valueOf(Formatting.GOLD) + "Starting practice match against " + String.valueOf(Formatting.AQUA) + request.botName() + String.valueOf(Formatting.GRAY) + " (" + safeRank.name() + " " + format.name() + ")")), false);
        return BotStartResult.success(request.botName());
    }

    public BotStartResult startDirectBotTeamBattle(ServerPlayerEntity player, String teamId, int level, boolean preview) {
        if (player == null) {
            return BotStartResult.failure("Only players can start a trainer test.");
        }
        if (teamId == null || teamId.isBlank()) {
            return BotStartResult.failure("Missing team id.");
        }
        if (ChallengeUtil.isPlayerInAnyBattle(player)) {
            return BotStartResult.failure("Cannot start trainer test while in battle.");
        }
        CombatRankConfig rankConfig = CombatRankManager.INSTANCE.getConfig();
        if (rankConfig == null || !rankConfig.isEnabled()) {
            return BotStartResult.failure("Combat Rank is disabled or not initialized.");
        }
        BotTeam team = BotTeamService.INSTANCE.getTeam(teamId);
        if (team == null) {
            return BotStartResult.failure("No loaded valid rank bot team found for id " + teamId + ".");
        }
        ChallengeFormat format = this.parseTeamFormat(team.getFormat());
        if (format == null) {
            return BotStartResult.failure("Team " + team.getId() + " has an invalid format.");
        }
        if (team.getPokemon().size() < format.getTotalPokemonSelected()) {
            return BotStartResult.failure("Team " + team.getId() + " does not contain enough Pokemon for " + format.name() + ".");
        }
        CombatRank safeRank = team.getRank() == null ? CombatRankManager.INSTANCE.getRankForQueue(player, format) : team.getRank();
        CombatRankConfig.BotFallbackConfig botConfig = rankConfig.getBotFallbackConfig();
        BotChallengeRequest request = new BotChallengeRequest(
            UUID.randomUUID().toString().replace("-", ""),
            player,
            Math.max(1, level),
            preview,
            format,
            BattleQueueType.RANKED,
            safeRank,
            CombatRankManager.INSTANCE.getEloForQueue(player, format),
            this.randomTrainerName(),
            team,
            botConfig.getAiSkill(safeRank),
            botConfig.getEloWinMultiplier(),
            botConfig.getEloLossMultiplier(),
            System.currentTimeMillis()
        );
        if (!this.prepareBotEntity(request, (ServerWorld)player.getWorld())) {
            return BotStartResult.failure("Could not prepare team " + team.getId() + ". Check species/forms/moves/items.");
        }
        MatchmakingManager.INSTANCE.removeFromQueue(player.getUuid());
        boolean scheduled = ArenaMatchManager.INSTANCE.scheduleBotMatch(request);
        if (!scheduled) {
            this.discardBot(request);
            return BotStartResult.failure("Unable to schedule match. Check arena/server state.");
        }
        player.sendMessage((Text)Text.literal((String)(String.valueOf(Formatting.GOLD) + "Starting practice match against " + String.valueOf(Formatting.AQUA) + request.botName() + String.valueOf(Formatting.GRAY) + " using team " + team.getId())), false);
        return BotStartResult.success(request.botName());
    }

    public boolean tryStartBotFallback(ServerPlayerEntity player, MatchmakingManager.QueueKey queue, long nowMillis) {
        if (player == null || queue == null || queue.queueType() == null) {
            return false;
        }
        CombatRankConfig rankConfig = CombatRankManager.INSTANCE.getConfig();
        if (rankConfig == null || !rankConfig.isEnabled()) {
            return false;
        }
        CombatRankConfig.BotFallbackConfig botConfig = rankConfig.getBotFallbackConfig();
        if (!botConfig.isEnabled()) {
            return false;
        }
        if (ChallengeUtil.isPlayerInAnyBattle(player)) {
            return false;
        }
        CombatRank rank = queue.rankedMatchRank() == null ? CombatRankManager.INSTANCE.getRankForQueue(player, queue.format()) : queue.rankedMatchRank();
        BotTeamService.TeamPoolConfig teamConfig = BotTeamService.INSTANCE.getConfig();
        BotTeamSelectionResult selection = BotTeamService.INSTANCE.selectTeam(new BotTeamSelectionContext(
            rank,
            queue.format().name(),
            "ALWAYS_HARD",
            teamConfig.competitiveOnlyByDefault(),
            teamConfig.minStrength(rank),
            List.of()
        ));
        if (!selection.success()) {
            this.warnMissingTeam(rank, queue.format());
            return false;
        }
        BotTeam team = selection.team();
        if (team.getPokemon().size() < queue.format().getTotalPokemonSelected()) {
            this.warnMissingTeam(rank, queue.format());
            return false;
        }
        BotChallengeRequest request = new BotChallengeRequest(
            UUID.randomUUID().toString().replace("-", ""),
            player,
            queue.level(),
            queue.preview(),
            queue.format(),
            queue.queueType(),
            rank,
            CombatRankManager.INSTANCE.getEloForQueue(player, queue.format()),
            this.randomTrainerName(),
            team,
            botConfig.getAiSkill(rank),
            botConfig.getEloWinMultiplier(),
            botConfig.getEloLossMultiplier(),
            nowMillis
        );
        if (!this.prepareBotEntity(request, (ServerWorld)player.getWorld())) {
            return false;
        }
        MatchmakingManager.INSTANCE.removeFromQueue(player.getUuid());
        boolean scheduled = ArenaMatchManager.INSTANCE.scheduleBotMatch(request);
        if (!scheduled) {
            this.discardBot(request);
            String matchLabel = queue.queueType().isRanked() ? "ranked match" : "match";
            player.sendMessage((Text)Text.literal((String)(String.valueOf(Formatting.RED) + "Unable to start " + matchLabel + " right now.")), false);
            return false;
        }
        player.sendMessage((Text)Text.literal((String)(String.valueOf(Formatting.GREEN) + "Match found against " + String.valueOf(Formatting.AQUA) + request.botName() + String.valueOf(Formatting.GREEN) + "! Preparing battle...")), false);
        return true;
    }

    public void beginLeadSelection(BotChallengeRequest request) {
        if (request == null || request.player() == null) {
            return;
        }
        ServerPlayerEntity player = this.resolvePlayer(request.player());
        if (player == null) {
            this.discardBot(request);
            return;
        }
        if (!this.ensureBotReadyForLeadSelection(request, player)) {
            player.sendMessage((Text)Text.literal((String)(String.valueOf(Formatting.RED) + "Could not prepare the opponent.")), false);
            CobblemonChallenge.LOGGER.warn("Could not prepare ranked opponent {} for lead selection. world={}, botWorld={}, removed={}",
                request.botName(),
                player.getWorld().getRegistryKey().getValue(),
                request.botEntity() == null || request.botEntity().getWorld() == null ? "null" : request.botEntity().getWorld().getRegistryKey().getValue(),
                request.botEntity() == null || request.botEntity().isRemoved());
            return;
        }
        BotLeadPokemonSelectionSession session = new BotLeadPokemonSelectionSession(UUID.randomUUID(), System.currentTimeMillis(), request);
        this.activeSelections.put(session.getUuid(), session);
        session.openPlayerMenu();
    }

    public void tickSelections() {
        if (this.activeSelections.isEmpty()) {
            return;
        }
        Iterator<Map.Entry<UUID, BotLeadPokemonSelectionSession>> iterator = this.activeSelections.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, BotLeadPokemonSelectionSession> entry = iterator.next();
            BotLeadPokemonSelectionSession session = entry.getValue();
            session.doTick();
            if (!session.isDone()) {
                continue;
            }
            iterator.remove();
        }
    }

    public void clearAll() {
        this.activeSelections.clear();
        for (NPCEntity npc : this.activeBotEntities.values()) {
            if (npc != null) {
                npc.discard();
            }
        }
        this.activeBotEntities.clear();
    }

    public void beginBattle(BotChallengeRequest request, List<Integer> playerSelection) {
        if (request == null || request.player() == null) {
            return;
        }
        ServerPlayerEntity player = this.resolvePlayer(request.player());
        if (player == null) {
            this.discardBot(request);
            return;
        }
        if (ChallengeUtil.isPlayerInAnyBattle(player)) {
            player.sendMessage((Text)Text.literal((String)(String.valueOf(Formatting.RED) + "Match cancelled because you entered another battle.")), false);
            ArenaMatchManager.INSTANCE.cancelBotSelectionAndReturn(request, "Match cancelled.");
            return;
        }
        try {
            ChallengeBattleBuilder builder = new ChallengeBattleBuilder();
            builder.lvlxpvbot(player, request.botEntity(), request.botParty(), request.level(), playerSelection, request.format(), request);
        }
        catch (ChallengeBuilderException exception) {
            player.sendMessage((Text)Text.literal((String)(String.valueOf(Formatting.RED) + "There was an error initializing the match.")), false);
            ArenaMatchManager.INSTANCE.cancelBotSelectionAndReturn(request, "Match initialization failed.");
        }
    }

    public boolean placeBotAt(BotChallengeRequest request, ArenaMatchConfig.ArenaPosition position) {
        if (request == null || request.player() == null || position == null || !position.isValid()) {
            return false;
        }
        ServerPlayerEntity player = this.resolvePlayer(request.player());
        if (player == null || player.getServer() == null) {
            return false;
        }
        ServerWorld world = this.resolveWorld(player.getServer(), position.getDimension());
        if (world == null || !this.prepareBotEntity(request, world)) {
            return false;
        }
        NPCEntity npc = request.botEntity();
        npc.refreshPositionAndAngles(position.getX(), position.getY(), position.getZ(), position.getYaw(), position.getPitch());
        if (npc.isRemoved() || npc.getWorld() != world) {
            return false;
        }
        if (!npc.isAlive()) {
            npc.setHealth(npc.getMaxHealth());
        }
        if (!world.getEntitiesByClass(NPCEntity.class, npc.getBoundingBox().expand(0.1), candidate -> candidate.getUuid().equals(npc.getUuid())).isEmpty()) {
            request.markBotSpawned(world);
            return true;
        }
        boolean spawned = world.spawnEntity(npc);
        if (spawned) {
            request.markBotSpawned(world);
        }
        return spawned;
    }

    public void onBattleStarted(UUID battleId, BotChallengeRequest request) {
        if (battleId == null || request == null || request.botEntity() == null) {
            return;
        }
        this.activeBotEntities.put(battleId, request.botEntity());
    }

    public void onBattleFinished(UUID battleId) {
        if (battleId == null) {
            return;
        }
        NPCEntity npc = this.activeBotEntities.remove(battleId);
        if (npc != null) {
            npc.discard();
        }
    }

    public void discardBot(BotChallengeRequest request) {
        if (request == null) {
            return;
        }
        request.clearBotSpawned();
        if (request.botEntity() != null) {
            request.botEntity().discard();
        }
    }

    private boolean ensureBotReadyForLeadSelection(BotChallengeRequest request, ServerPlayerEntity player) {
        if (request == null || player == null) {
            return false;
        }
        NPCEntity npc = request.botEntity();
        ServerWorld world = (ServerWorld)player.getWorld();
        if (npc != null && request.botParty() != null && request.isBotSpawnedIn(world) && npc.getWorld() == world && !npc.isRemoved()) {
            if (!npc.isAlive()) {
                npc.setHealth(npc.getMaxHealth());
            }
            return true;
        }
        return this.ensureBotSpawnedNearPlayer(request);
    }

    private boolean ensureBotSpawnedNearPlayer(BotChallengeRequest request) {
        ServerPlayerEntity player = this.resolvePlayer(request.player());
        if (player == null) {
            return false;
        }
        ServerWorld world = (ServerWorld)player.getWorld();
        if (!this.prepareBotEntity(request, world)) {
            return false;
        }
        NPCEntity npc = request.botEntity();
        Vec3d look = Vec3d.fromPolar(0.0f, player.getYaw()).multiply(OPPONENT_SPAWN_DISTANCE);
        Vec3d base = player.getPos().add(look.x, 0.0, look.z);
        npc.refreshPositionAndAngles(base.x, base.y, base.z, player.getYaw() + 180.0f, 0.0f);
        if (!world.getEntitiesByClass(NPCEntity.class, npc.getBoundingBox().expand(0.1), candidate -> candidate.getUuid().equals(npc.getUuid())).isEmpty()) {
            request.markBotSpawned(world);
            return true;
        }
        boolean spawned = world.spawnEntity(npc);
        if (spawned) {
            request.markBotSpawned(world);
        }
        return spawned;
    }

    private boolean prepareBotEntity(BotChallengeRequest request, ServerWorld world) {
        if (request == null || world == null || request.botEntity() != null && request.botEntity().getWorld() == world && !request.botEntity().isRemoved()) {
            return request != null && request.botEntity() != null && request.botParty() != null;
        }
        try {
            if (request.botEntity() != null) {
                request.botEntity().discard();
            }
            request.clearBotSpawned();
            NPCEntity npc = new NPCEntity(world);
            var npcClass = NPCClasses.INSTANCE.getByName("standard");
            npc.setNpc(npcClass == null ? NPCClasses.INSTANCE.dummy() : npcClass);
            npc.setCustomName((Text)Text.literal((String)request.botName()));
            npc.setCustomNameVisible(true);
            npc.setMovable(Boolean.FALSE);
            npc.setInvulnerable(Boolean.TRUE);
            npc.setSkill(Integer.valueOf(this.resolveBattleSkill(request)));
            NPCPartyStore party = new NPCPartyStore(npc);
            int index = 0;
            for (BotPokemonSpec pokemonSpec : BotTeamStrategyPlanner.INSTANCE.orderForBattle(request.team(), request.format())) {
                if (index >= 6) {
                    break;
                }
                Pokemon pokemon = PokemonProperties.Companion.parse(pokemonSpec.toPokemonPropertiesString(request.level())).create(request.player());
                this.applyResolvedForm(pokemon, pokemonSpec);
                pokemon.setLevel(request.level());
                pokemon.heal();
                party.set(index, pokemon);
                ++index;
            }
            if (party.occupied() < request.format().getTotalPokemonSelected()) {
                this.warnInvalidTeam(request, null);
                return false;
            }
            npc.setParty(party);
            request.setBotEntity(npc, party);
            return true;
        }
        catch (Exception exception) {
            this.warnInvalidTeam(request, exception);
            return false;
        }
    }

    private int resolveBattleSkill(BotChallengeRequest request) {
        if (request == null) {
            return 1;
        }
        int configured = Math.max(1, request.aiSkill());
        CombatRank rank = request.botRank() == null ? CombatRank.BRONZE : request.botRank();
        int floor = switch (rank) {
            case BRONZE -> 1;
            case SILVER -> 2;
            case GOLD -> 4;
            case PLATINUM -> 5;
            case DIAMOND -> 6;
            case MASTER -> 7;
            case LEGEND -> 8;
        };
        if (request.team() != null && request.team().getEstimatedStrength() >= 90) {
            floor += 1;
        }
        return Math.min(10, Math.max(configured, floor));
    }

    private ServerPlayerEntity resolvePlayer(ServerPlayerEntity fallback) {
        if (fallback == null || fallback.getServer() == null) {
            return fallback;
        }
        ServerPlayerEntity online = fallback.getServer().getPlayerManager().getPlayer(fallback.getUuid());
        return online == null ? fallback : online;
    }

    private ChallengeFormat parseTeamFormat(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        for (ChallengeFormat format : ChallengeFormat.values()) {
            if (format.name().equals(value) || format.name().equalsIgnoreCase(value)) {
                return format;
            }
        }
        return null;
    }

    private void applyResolvedForm(Pokemon pokemon, BotPokemonSpec pokemonSpec) {
        if (pokemon == null || pokemonSpec == null) {
            return;
        }
        String formId = pokemonSpec.getResolvedForm();
        FormData form = this.resolvePokemonForm(pokemon, formId);
        LinkedHashSet<String> forcedAspects = new LinkedHashSet<>(pokemon.getForcedAspects());
        for (String aspect : pokemonSpec.getAspects()) {
            if (aspect != null && !aspect.isBlank()) {
                forcedAspects.add(aspect.trim());
            }
        }
        if (form != null) {
            pokemon.setForm(form);
            forcedAspects.addAll(form.getAspects());
        } else if (formId != null && !formId.isBlank()) {
            CobblemonChallenge.LOGGER.warn("Could not resolve form {} for ranked opponent Pokemon {}", formId, pokemonSpec.getResolvedSpecies());
        }
        if (!forcedAspects.isEmpty()) {
            pokemon.setForcedAspects(forcedAspects);
        }
        pokemon.updateAspects();
        pokemon.updateForm();
    }

    private FormData resolvePokemonForm(Pokemon pokemon, String formId) {
        if (pokemon == null || formId == null || formId.isBlank()) {
            return null;
        }
        String normalized = compactKey(formId);
        if (normalized.isBlank() || "normal".equals(normalized) || "base".equals(normalized) || "standard".equals(normalized)) {
            return pokemon.getSpecies().getStandardForm();
        }
        for (FormData candidate : pokemon.getSpecies().getForms()) {
            if (candidate == null) {
                continue;
            }
            if (compactKey(candidate.formOnlyShowdownId()).equals(normalized)
                || compactKey(candidate.showdownId()).equals(normalized)
                || compactKey(candidate.getName()).equals(normalized)) {
                return candidate;
            }
            for (String aspect : candidate.getAspects()) {
                if (compactKey(aspect).equals(normalized)) {
                    return candidate;
                }
            }
        }
        return null;
    }

    private static String compactKey(String value) {
        return value == null ? "" : value.toLowerCase(Locale.ROOT).replace(":", "").replace("_", "").replace("-", "").replace(" ", "");
    }

    private String randomTrainerName() {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        String base = TRAINER_BASE_NAMES[random.nextInt(TRAINER_BASE_NAMES.length)];
        String secondary = TRAINER_SECONDARY_NAMES[random.nextInt(TRAINER_SECONDARY_NAMES.length)];
        return switch (random.nextInt(8)) {
            case 0 -> base + secondary;
            case 1 -> base + "_" + secondary;
            case 2 -> base + secondary + random.nextInt(2, 100);
            case 3 -> base + "_" + secondary + random.nextInt(2, 100);
            case 4 -> secondary + base;
            case 5 -> secondary + base + random.nextInt(2, 100);
            case 6 -> base + random.nextInt(7, 1000);
            default -> base;
        };
    }

    private ServerWorld resolveWorld(MinecraftServer server, String dimensionKey) {
        if (server == null || dimensionKey == null || dimensionKey.isBlank()) {
            return null;
        }
        Identifier dimensionId = Identifier.tryParse((String)dimensionKey);
        if (dimensionId == null) {
            return null;
        }
        return server.getWorld(RegistryKey.of((RegistryKey)RegistryKeys.WORLD, (Identifier)dimensionId));
    }

    private void warnMissingTeam(CombatRank rank, ChallengeFormat format) {
        String key = (rank == null ? "UNKNOWN" : rank.name()) + "|" + (format == null ? "UNKNOWN" : format.name());
        if (this.missingTeamWarnings.add(key)) {
            CobblemonChallenge.LOGGER.warn("No valid ranked bot team configured for {} {}", rank, format);
        }
    }

    private void warnInvalidTeam(BotChallengeRequest request, Exception exception) {
        String key = "invalid|" + (request == null || request.botRank() == null ? "UNKNOWN" : request.botRank().name()) + "|" + (request == null || request.format() == null ? "UNKNOWN" : request.format().name());
        if (!this.missingTeamWarnings.add(key)) {
            return;
        }
        if (exception == null) {
            CobblemonChallenge.LOGGER.warn("Ranked bot team {} does not contain enough valid Pokemon for {}", request.botName(), request.format());
        } else {
            CobblemonChallenge.LOGGER.warn("Failed to prepare ranked bot team {} for {}", request.botName(), request.format(), exception);
        }
    }

    public record BotStartResult(boolean success, String message) {
        private static BotStartResult success(String opponentName) {
            return new BotStartResult(true, "Matched against " + opponentName + ".");
        }

        private static BotStartResult failure(String message) {
            return new BotStartResult(false, message == null || message.isBlank() ? "Unable to start match." : message);
        }
    }

    public static final class BotChallengeRequest {
        private final String id;
        private final ServerPlayerEntity player;
        private final int level;
        private final boolean preview;
        private final ChallengeFormat format;
        private final BattleQueueType queueType;
        private final CombatRank botRank;
        private final int virtualOpponentElo;
        private final String botName;
        private final BotTeam team;
        private final int aiSkill;
        private final double winMultiplier;
        private final double lossMultiplier;
        private final long createdAtMillis;
        private final ChallengeCommand.ChallengeRequest menuRequest;
        private NPCEntity botEntity;
        private NPCPartyStore botParty;
        private RegistryKey<World> spawnedWorldKey;

        private BotChallengeRequest(String id, ServerPlayerEntity player, int level, boolean preview, ChallengeFormat format, BattleQueueType queueType, CombatRank botRank, int virtualOpponentElo, String botName, BotTeam team, int aiSkill, double winMultiplier, double lossMultiplier, long createdAtMillis) {
            this.id = id;
            this.player = player;
            this.level = level;
            this.preview = preview;
            this.format = format;
            this.queueType = queueType;
            this.botRank = botRank;
            this.virtualOpponentElo = Math.max(0, virtualOpponentElo);
            this.botName = botName == null || botName.isBlank() ? "Ranked Bot" : botName;
            this.team = team;
            this.aiSkill = Math.max(1, aiSkill);
            this.winMultiplier = Math.max(0.0, winMultiplier);
            this.lossMultiplier = Math.max(0.0, lossMultiplier);
            this.createdAtMillis = createdAtMillis;
            this.menuRequest = new ChallengeCommand.ChallengeRequest(this.id, player, player, level, preview, createdAtMillis, format, queueType);
        }

        public String id() {
            return this.id;
        }

        public ServerPlayerEntity player() {
            return this.player;
        }

        public int level() {
            return this.level;
        }

        public boolean preview() {
            return this.preview;
        }

        public ChallengeFormat format() {
            return this.format;
        }

        public BattleQueueType queueType() {
            return this.queueType;
        }

        public CombatRank botRank() {
            return this.botRank;
        }

        public int virtualOpponentElo() {
            return this.virtualOpponentElo;
        }

        public String botName() {
            return this.botName;
        }

        public BotTeam team() {
            return this.team;
        }

        public int aiSkill() {
            return this.aiSkill;
        }

        public double winMultiplier() {
            return this.winMultiplier;
        }

        public double lossMultiplier() {
            return this.lossMultiplier;
        }

        public long createdAtMillis() {
            return this.createdAtMillis;
        }

        public ChallengeCommand.ChallengeRequest menuRequest() {
            return this.menuRequest;
        }

        public NPCEntity botEntity() {
            return this.botEntity;
        }

        public NPCPartyStore botParty() {
            return this.botParty;
        }

        private void setBotEntity(NPCEntity botEntity, NPCPartyStore botParty) {
            this.botEntity = botEntity;
            this.botParty = botParty;
            this.spawnedWorldKey = null;
        }

        private void markBotSpawned(ServerWorld world) {
            this.spawnedWorldKey = world == null ? null : world.getRegistryKey();
        }

        private void clearBotSpawned() {
            this.spawnedWorldKey = null;
        }

        private boolean isBotSpawnedIn(ServerWorld world) {
            return world != null && this.spawnedWorldKey != null && this.spawnedWorldKey.equals(world.getRegistryKey());
        }
    }
}
