/*
 * Decompiled with CFR 0.152.
 */
package com.turtlehoarder.cobblemonchallenge.common.matchmaking;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.turtlehoarder.cobblemonchallenge.common.CobblemonChallenge;
import com.turtlehoarder.cobblemonchallenge.common.command.ChallengeCommand;
import com.turtlehoarder.cobblemonchallenge.common.matchmaking.ArenaMatchConfig;
import com.turtlehoarder.cobblemonchallenge.common.util.ChallengeUtil;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.Reader;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.CopyOption;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.attribute.FileAttribute;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;

public class ArenaMatchManager {
    public static final ArenaMatchManager INSTANCE = new ArenaMatchManager();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_PATH = Path.of("config", "cobblemonchallenge", "arena.json");
    private static final Path LEGACY_CONFIG_PATH = Path.of("config", "cobblemonchallenge-arena.json");
    private final Map<String, PendingArenaMatch> pendingMatches = new ConcurrentHashMap<String, PendingArenaMatch>();
    private final Map<String, PendingBotArenaMatch> pendingBotMatches = new ConcurrentHashMap<String, PendingBotArenaMatch>();
    private final Map<UUID, ActiveArenaMatch> activeBattles = new ConcurrentHashMap<UUID, ActiveArenaMatch>();
    private final Map<UUID, LockedPlayerState> lockedPlayers = new ConcurrentHashMap<UUID, LockedPlayerState>();
    private final Map<UUID, PendingReturnTeleport> pendingReturns = new ConcurrentHashMap<UUID, PendingReturnTeleport>();
    private ArenaMatchConfig config = ArenaMatchConfig.defaultConfig();
    private MinecraftServer server;
    private static final int RETURN_DELAY_SECONDS = 5;
    private static final int MAX_TELEPORT_ATTEMPTS = 3;
    private static final int MAX_RETURN_TELEPORT_ATTEMPTS = 5;
    private static final long STUCK_BATTLE_TIMEOUT_MILLIS = 480000L;

    private ArenaMatchManager() {
    }

    public void onServerStarted(MinecraftServer minecraftServer) {
        this.server = minecraftServer;
        this.config = this.loadConfig();
    }

    public void onServerStopping() {
        this.pendingMatches.clear();
        this.pendingBotMatches.clear();
        this.activeBattles.clear();
        this.lockedPlayers.clear();
        this.pendingReturns.clear();
        this.server = null;
    }

    public synchronized boolean scheduleQueuedMatch(ChallengeCommand.ChallengeRequest request) {
        if (request == null || this.server == null) {
            return false;
        }
        if (!this.config.isEnabled() || !this.config.isConfigured()) {
            request.challengerPlayer().sendMessage((Text)Text.literal((String)(String.valueOf(Formatting.YELLOW) + "Arena is not configured. Starting lead selection at current location.")), false);
            request.challengedPlayer().sendMessage((Text)Text.literal((String)(String.valueOf(Formatting.YELLOW) + "Arena is not configured. Starting lead selection at current location.")), false);
            ChallengeCommand.beginChallengeRequest(request);
            return true;
        }
        PlayerReturnState challengerReturnState = this.captureReturnState(request.challengerPlayer());
        PlayerReturnState challengedReturnState = this.captureReturnState(request.challengedPlayer());
        PendingArenaMatch pendingArenaMatch = new PendingArenaMatch(request, Math.max(1, this.config.getCountdownSeconds()), challengerReturnState, challengedReturnState, 0);
        this.pendingMatches.put(request.id(), pendingArenaMatch);
        int preTeleportEffectTicks = Math.max(40, pendingArenaMatch.remainingSeconds() * 20 + 20);
        this.applyTransitionEffects(request.challengerPlayer(), preTeleportEffectTicks);
        this.applyTransitionEffects(request.challengedPlayer(), preTeleportEffectTicks);
        this.sendCountdownMessage(request.challengerPlayer(), pendingArenaMatch.remainingSeconds());
        this.sendCountdownMessage(request.challengedPlayer(), pendingArenaMatch.remainingSeconds());
        return true;
    }

    public synchronized boolean scheduleBotMatch(RankedBotMatchManager.BotChallengeRequest request) {
        if (request == null || this.server == null) {
            return false;
        }
        if (!this.config.isEnabled() || !this.config.isConfigured()) {
            request.player().sendMessage((Text)Text.literal((String)(String.valueOf(Formatting.YELLOW) + "Arena is not configured. Starting " + this.getBotBattleLabel(request) + " at current location.")), false);
            RankedBotMatchManager.INSTANCE.beginLeadSelection(request);
            return true;
        }
        PlayerReturnState returnState = this.captureReturnState(request.player());
        PendingBotArenaMatch pendingArenaMatch = new PendingBotArenaMatch(request, Math.max(1, this.config.getCountdownSeconds()), returnState, 0);
        this.pendingBotMatches.put(request.id(), pendingArenaMatch);
        int preTeleportEffectTicks = Math.max(40, pendingArenaMatch.remainingSeconds() * 20 + 20);
        this.applyTransitionEffects(request.player(), preTeleportEffectTicks);
        this.sendCountdownMessage(request.player(), pendingArenaMatch.remainingSeconds());
        return true;
    }

    public void tickSecond(MinecraftServer minecraftServer) {
        if (minecraftServer == null) {
            return;
        }
        if (!this.pendingMatches.isEmpty()) {
            ArrayList<String> expiredMatches = new ArrayList<String>();
            for (Map.Entry<String, PendingArenaMatch> entry : this.pendingMatches.entrySet()) {
                PendingArenaMatch pendingArenaMatch = entry.getValue();
                ChallengeCommand.ChallengeRequest request = pendingArenaMatch.request();
                ServerPlayerEntity challenger = this.resolvePendingParticipant(request, true);
                ServerPlayerEntity challenged = this.resolvePendingParticipant(request, false);
                if (challenger == null || challenged == null) {
                    expiredMatches.add(entry.getKey());
                    continue;
                }
                int newRemaining = pendingArenaMatch.remainingSeconds() - 1;
                if (newRemaining > 0) {
                    PendingArenaMatch updated = pendingArenaMatch.withRemainingSeconds(newRemaining);
                    this.pendingMatches.put(entry.getKey(), updated);
                    this.sendCountdownMessage(challenger, newRemaining);
                    this.sendCountdownMessage(challenged, newRemaining);
                    continue;
                }
                ArenaMatchConfig.ArenaPosition positionOne = this.config.getPositionOne();
                ArenaMatchConfig.ArenaPosition positionTwo = this.config.getPositionTwo();
                boolean challengerTeleported = this.teleportPlayer(challenger, positionOne);
                boolean challengedTeleported = this.teleportPlayer(challenged, positionTwo);
                if (!challengerTeleported || !challengedTeleported) {
                    int nextAttempt = pendingArenaMatch.teleportAttempts() + 1;
                    if (nextAttempt >= 3) {
                        challenger.sendMessage((Text)Text.literal((String)(String.valueOf(Formatting.RED) + "Failed to teleport to arena. Match cancelled.")), false);
                        challenged.sendMessage((Text)Text.literal((String)(String.valueOf(Formatting.RED) + "Failed to teleport to arena. Match cancelled.")), false);
                        expiredMatches.add(entry.getKey());
                        continue;
                    }
                    this.pendingMatches.put(entry.getKey(), pendingArenaMatch.withRemainingSeconds(1).withTeleportAttempts(nextAttempt));
                    challenger.sendMessage((Text)Text.literal((String)(String.valueOf(Formatting.YELLOW) + "Teleport retry " + nextAttempt + "/3...")), true);
                    challenged.sendMessage((Text)Text.literal((String)(String.valueOf(Formatting.YELLOW) + "Teleport retry " + nextAttempt + "/3...")), true);
                    continue;
                }
                this.lockedPlayers.put(challenger.getUuid(), new LockedPlayerState(positionOne, pendingArenaMatch.challengerReturnState()));
                this.lockedPlayers.put(challenged.getUuid(), new LockedPlayerState(positionTwo, pendingArenaMatch.challengedReturnState()));
                this.applyCameraCommand(challenger, this.config.getThirdPersonOnCommand());
                this.applyCameraCommand(challenged, this.config.getThirdPersonOnCommand());
                challenger.sendMessage((Text)Text.literal((String)(String.valueOf(Formatting.GREEN) + "Arena ready. Starting battle...")), false);
                challenged.sendMessage((Text)Text.literal((String)(String.valueOf(Formatting.GREEN) + "Arena ready. Starting battle...")), false);
                ChallengeCommand.beginChallengeRequest(request);
                expiredMatches.add(entry.getKey());
            }
            expiredMatches.forEach(this.pendingMatches::remove);
        }
        if (!this.pendingBotMatches.isEmpty()) {
            ArrayList<String> expiredMatches = new ArrayList<String>();
            for (Map.Entry<String, PendingBotArenaMatch> entry : this.pendingBotMatches.entrySet()) {
                PendingBotArenaMatch pendingArenaMatch = entry.getValue();
                RankedBotMatchManager.BotChallengeRequest request = pendingArenaMatch.request();
                ServerPlayerEntity player = request == null || request.player().getServer() == null ? null : request.player().getServer().getPlayerManager().getPlayer(request.player().getUuid());
                if (player == null) {
                    RankedBotMatchManager.INSTANCE.discardBot(request);
                    expiredMatches.add(entry.getKey());
                    continue;
                }
                int newRemaining = pendingArenaMatch.remainingSeconds() - 1;
                if (newRemaining > 0) {
                    this.pendingBotMatches.put(entry.getKey(), pendingArenaMatch.withRemainingSeconds(newRemaining));
                    this.sendCountdownMessage(player, newRemaining);
                    continue;
                }
                ArenaMatchConfig.ArenaPosition positionOne = this.config.getPositionOne();
                ArenaMatchConfig.ArenaPosition positionTwo = this.config.getPositionTwo();
                boolean playerTeleported = this.teleportPlayer(player, positionOne);
                boolean botPlaced = RankedBotMatchManager.INSTANCE.placeBotAt(request, positionTwo);
                if (!playerTeleported || !botPlaced) {
                    int nextAttempt = pendingArenaMatch.teleportAttempts() + 1;
                    if (nextAttempt >= 3) {
                        player.sendMessage((Text)Text.literal((String)(String.valueOf(Formatting.RED) + "Failed to prepare arena for " + this.getBotBattleLabel(request) + ". Match cancelled.")), false);
                        RankedBotMatchManager.INSTANCE.discardBot(request);
                        expiredMatches.add(entry.getKey());
                        continue;
                    }
                    this.pendingBotMatches.put(entry.getKey(), pendingArenaMatch.withRemainingSeconds(1).withTeleportAttempts(nextAttempt));
                    player.sendMessage((Text)Text.literal((String)(String.valueOf(Formatting.YELLOW) + "Bot arena retry " + nextAttempt + "/3...")), true);
                    continue;
                }
                this.lockedPlayers.put(player.getUuid(), new LockedPlayerState(positionOne, pendingArenaMatch.returnState()));
                this.applyCameraCommand(player, this.config.getThirdPersonOnCommand());
                player.sendMessage((Text)Text.literal((String)(String.valueOf(Formatting.GREEN) + "Arena ready. Starting " + this.getBotBattleLabel(request) + "...")), false);
                RankedBotMatchManager.INSTANCE.beginLeadSelection(request);
                expiredMatches.add(entry.getKey());
            }
            expiredMatches.forEach(this.pendingBotMatches::remove);
        }
        this.cleanupStaleActiveBattles(minecraftServer);
        this.processPendingReturns(minecraftServer);
    }

    public void enforceLocks(MinecraftServer minecraftServer) {
        if (minecraftServer == null || this.lockedPlayers.isEmpty() || !this.config.shouldLockPlayers()) {
            return;
        }
        for (Map.Entry<UUID, LockedPlayerState> entry : this.lockedPlayers.entrySet()) {
            ServerPlayerEntity player = minecraftServer.getPlayerManager().getPlayer(entry.getKey());
            if (player == null) continue;
            ArenaMatchConfig.ArenaPosition lockPosition = entry.getValue().lockPosition();
            if (!this.sameDimension(player, lockPosition.getDimension())) {
                this.teleportPlayer(player, lockPosition);
                continue;
            }
            double distance = player.getPos().squaredDistanceTo(new Vec3d(lockPosition.getX(), lockPosition.getY(), lockPosition.getZ()));
            if (distance > 0.0025) {
                this.teleportPlayer(player, lockPosition);
            }
            player.setVelocity(Vec3d.ZERO);
            player.velocityModified = true;
        }
    }

    public void onBattleStarted(UUID battleId, ChallengeCommand.ChallengeRequest request) {
        if (battleId == null || request == null) {
            return;
        }
        this.activeBattles.put(battleId, new ActiveArenaMatch(request.challengerPlayer().getUuid(), request.challengedPlayer().getUuid(), System.currentTimeMillis()));
    }

    public void onBotBattleStarted(UUID battleId, RankedBotMatchManager.BotChallengeRequest request) {
        if (battleId == null || request == null || request.player() == null) {
            return;
        }
        this.activeBattles.put(battleId, new ActiveArenaMatch(request.player().getUuid(), null, System.currentTimeMillis()));
    }

    public void onBattleFinished(UUID battleId) {
        if (battleId == null) {
            return;
        }
        ActiveArenaMatch activeArenaMatch = this.activeBattles.remove(battleId);
        if (activeArenaMatch == null) {
            return;
        }
        this.scheduleReturn(activeArenaMatch.challengerId());
        this.scheduleReturn(activeArenaMatch.challengedId());
        RankedBotMatchManager.INSTANCE.onBattleFinished(battleId);
    }

    public void onPlayerQuit(ServerPlayerEntity player) {
        if (player == null) {
            return;
        }
        UUID playerId = player.getUuid();
        this.pendingMatches.entrySet().removeIf(entry -> {
            ChallengeCommand.ChallengeRequest request = ((PendingArenaMatch)entry.getValue()).request();
            return request.challengerPlayer().getUuid().equals(playerId) || request.challengedPlayer().getUuid().equals(playerId);
        });
        this.pendingBotMatches.entrySet().removeIf(entry -> {
            RankedBotMatchManager.BotChallengeRequest request = ((PendingBotArenaMatch)entry.getValue()).request();
            if (request != null && request.player().getUuid().equals(playerId)) {
                RankedBotMatchManager.INSTANCE.discardBot(request);
                return true;
            }
            return false;
        });
        this.lockedPlayers.remove(playerId);
        this.pendingReturns.remove(playerId);
    }

    public void cancelSelectionAndReturn(ChallengeCommand.ChallengeRequest request, String reasonMessage) {
        if (request == null) {
            return;
        }
        this.pendingMatches.remove(request.id());
        this.returnLockedPlayer(request.challengerPlayer(), reasonMessage);
        this.returnLockedPlayer(request.challengedPlayer(), reasonMessage);
    }

    public void cancelBotSelectionAndReturn(RankedBotMatchManager.BotChallengeRequest request, String reasonMessage) {
        if (request == null) {
            return;
        }
        this.pendingBotMatches.remove(request.id());
        RankedBotMatchManager.INSTANCE.discardBot(request);
        this.returnLockedPlayer(request.player(), reasonMessage);
    }

    public synchronized boolean setArenaPositionFromPlayer(ServerPlayerEntity player, int slot) {
        if (player == null || slot < 1 || slot > 2) {
            return false;
        }
        ArenaMatchConfig.ArenaPosition newPosition = new ArenaMatchConfig.ArenaPosition(player.getWorld().getRegistryKey().getValue().toString(), player.getX(), player.getY(), player.getZ(), player.getYaw(), player.getPitch());
        if (slot == 1) {
            this.config.setPositionOne(newPosition);
        } else {
            this.config.setPositionTwo(newPosition);
        }
        this.saveConfig();
        return true;
    }

    public synchronized void reloadConfig() {
        this.config = this.loadConfig();
    }

    public boolean isArenaReady() {
        return this.server != null && this.config.isEnabled() && this.config.isConfigured();
    }

    public boolean testTeleportToArena(ServerPlayerEntity player, int slot) {
        ArenaMatchConfig.ArenaPosition position;
        if (player == null) {
            return false;
        }
        ArenaMatchConfig.ArenaPosition arenaPosition = position = slot == 2 ? this.config.getPositionTwo() : this.config.getPositionOne();
        if (position == null || !position.isValid()) {
            return false;
        }
        return this.teleportPlayer(player, position);
    }

    public boolean testTeleportBack(ServerPlayerEntity player) {
        if (player == null) {
            return false;
        }
        LockedPlayerState state = this.lockedPlayers.get(player.getUuid());
        if (state == null) {
            return false;
        }
        boolean success = this.restorePlayerNow(player.getUuid(), state);
        if (success) {
            this.pendingReturns.remove(player.getUuid());
        }
        return success;
    }

    public List<Text> getArenaConfigInfo() {
        ArrayList<Text> lines = new ArrayList<Text>();
        lines.add((Text)Text.literal((String)(String.valueOf(Formatting.GOLD) + "Arena Config")));
        lines.add((Text)Text.literal((String)(String.valueOf(Formatting.YELLOW) + "Enabled: " + String.valueOf(Formatting.WHITE) + this.config.isEnabled())));
        lines.add((Text)Text.literal((String)(String.valueOf(Formatting.YELLOW) + "Countdown: " + String.valueOf(Formatting.WHITE) + this.config.getCountdownSeconds() + "s")));
        lines.add((Text)Text.literal((String)(String.valueOf(Formatting.YELLOW) + "Position 1: " + String.valueOf(Formatting.WHITE) + this.formatPosition(this.config.getPositionOne()))));
        lines.add((Text)Text.literal((String)(String.valueOf(Formatting.YELLOW) + "Position 2: " + String.valueOf(Formatting.WHITE) + this.formatPosition(this.config.getPositionTwo()))));
        lines.add((Text)Text.literal((String)(String.valueOf(Formatting.GRAY) + "File: " + String.valueOf(CONFIG_PATH.toAbsolutePath()))));
        return lines;
    }

    private String formatPosition(ArenaMatchConfig.ArenaPosition position) {
        if (position == null || !position.isValid()) {
            return "Not set";
        }
        return position.getDimension() + " | " + String.format("%.2f %.2f %.2f", position.getX(), position.getY(), position.getZ()) + " | yaw " + String.format("%.1f", Float.valueOf(position.getYaw())) + " pitch " + String.format("%.1f", Float.valueOf(position.getPitch()));
    }

    private void scheduleReturn(UUID playerId) {
        if (playerId == null) {
            return;
        }
        LockedPlayerState lockedPlayerState = this.lockedPlayers.get(playerId);
        if (lockedPlayerState == null) {
            return;
        }
        this.pendingReturns.put(playerId, new PendingReturnTeleport(5, lockedPlayerState, 0));
        if (this.server == null) {
            return;
        }
        ServerPlayerEntity player = this.server.getPlayerManager().getPlayer(playerId);
        if (player == null) {
            return;
        }
        player.sendMessage((Text)Text.literal((String)(String.valueOf(Formatting.GOLD) + "Battle finished! " + String.valueOf(Formatting.WHITE) + "Returning to your previous location in " + String.valueOf(Formatting.AQUA) + "5" + String.valueOf(Formatting.WHITE) + " seconds...")), false);
    }

    private void processPendingReturns(MinecraftServer minecraftServer) {
        if (this.pendingReturns.isEmpty()) {
            return;
        }
        ArrayList<UUID> finished = new ArrayList<UUID>();
        for (Map.Entry<UUID, PendingReturnTeleport> entry : this.pendingReturns.entrySet()) {
            UUID playerId = entry.getKey();
            PendingReturnTeleport pendingReturn = entry.getValue();
            ServerPlayerEntity player = minecraftServer.getPlayerManager().getPlayer(playerId);
            if (player == null) {
                finished.add(playerId);
                continue;
            }
            int seconds = pendingReturn.secondsRemaining() - 1;
            if (seconds > 0) {
                this.pendingReturns.put(playerId, pendingReturn.withSecondsRemaining(seconds));
                player.sendMessage((Text)Text.literal((String)(String.valueOf(Formatting.GOLD) + "Returning to your previous location in " + String.valueOf(Formatting.AQUA) + seconds + String.valueOf(Formatting.GOLD) + " second(s)...")), true);
                continue;
            }
            player.sendMessage((Text)Text.literal((String)(String.valueOf(Formatting.LIGHT_PURPLE) + "Teleporting you back to your previous position...")), false);
            this.applyTransitionEffects(player, 50);
            boolean restored = this.restorePlayerNow(playerId, pendingReturn.lockedState());
            if (restored) {
                finished.add(playerId);
                continue;
            }
            int nextAttempt = pendingReturn.attempts() + 1;
            if (nextAttempt >= 5) {
                this.lockedPlayers.remove(playerId);
                player.sendMessage((Text)Text.literal((String)(String.valueOf(Formatting.RED) + "Could not return you automatically. Use /matchmake arena testback after reloading chunks.")), false);
                finished.add(playerId);
                continue;
            }
            this.pendingReturns.put(playerId, new PendingReturnTeleport(1, pendingReturn.lockedState(), nextAttempt));
            player.sendMessage((Text)Text.literal((String)(String.valueOf(Formatting.YELLOW) + "Return teleport retry " + nextAttempt + "/5...")), true);
        }
        finished.forEach(this.pendingReturns::remove);
    }

    private void returnLockedPlayer(ServerPlayerEntity player, String reasonMessage) {
        if (player == null) {
            return;
        }
        if (reasonMessage != null && !reasonMessage.isBlank()) {
            player.sendMessage((Text)Text.literal((String)(String.valueOf(Formatting.RED) + reasonMessage)), false);
        }
        if (!this.lockedPlayers.containsKey(player.getUuid())) {
            return;
        }
        this.scheduleReturn(player.getUuid());
    }

    private ServerPlayerEntity resolvePendingParticipant(ChallengeCommand.ChallengeRequest request, boolean challengerSide) {
        ServerPlayerEntity fallback;
        ServerPlayerEntity onlinePlayer;
        UUID playerId;
        if (request == null) {
            return null;
        }
        UUID uUID = playerId = challengerSide ? request.challengerPlayer().getUuid() : request.challengedPlayer().getUuid();
        if (this.server != null && (onlinePlayer = this.server.getPlayerManager().getPlayer(playerId)) != null) {
            return onlinePlayer;
        }
        ServerPlayerEntity serverPlayerEntity = fallback = challengerSide ? request.challengerPlayer() : request.challengedPlayer();
        if (fallback != null && !fallback.isRemoved()) {
            return fallback;
        }
        return null;
    }

    private void cleanupStaleActiveBattles(MinecraftServer minecraftServer) {
        if (this.activeBattles.isEmpty()) {
            return;
        }
        ArrayList<UUID> staleBattles = new ArrayList<UUID>();
        long now = System.currentTimeMillis();
        for (Map.Entry<UUID, ActiveArenaMatch> entry : this.activeBattles.entrySet()) {
            boolean challengedInBattle;
            ActiveArenaMatch activeArenaMatch = entry.getValue();
            ServerPlayerEntity challenger = minecraftServer.getPlayerManager().getPlayer(activeArenaMatch.challengerId());
            ServerPlayerEntity challenged = activeArenaMatch.challengedId() == null ? null : minecraftServer.getPlayerManager().getPlayer(activeArenaMatch.challengedId());
            boolean challengerInBattle = challenger != null && ChallengeUtil.isPlayerInAnyBattle(challenger);
            boolean bl = challengedInBattle = challenged != null && ChallengeUtil.isPlayerInAnyBattle(challenged);
            if (challengerInBattle || challengedInBattle) {
                if (now - activeArenaMatch.startedAtMillis() <= 480000L) continue;
                if (challenger != null) {
                    challenger.sendMessage((Text)Text.literal((String)(String.valueOf(Formatting.RED) + "Battle timeout protection activated. Returning you to previous location.")), false);
                }
                if (challenged != null) {
                    challenged.sendMessage((Text)Text.literal((String)(String.valueOf(Formatting.RED) + "Battle timeout protection activated. Returning you to previous location.")), false);
                }
                staleBattles.add(entry.getKey());
                continue;
            }
            staleBattles.add(entry.getKey());
        }
        for (UUID battleId : staleBattles) {
            this.onBattleFinished(battleId);
        }
    }

    private boolean restorePlayerNow(UUID playerId, LockedPlayerState lockedPlayerState) {
        if (lockedPlayerState == null || this.server == null) {
            return false;
        }
        ServerPlayerEntity player = this.server.getPlayerManager().getPlayer(playerId);
        if (player == null) {
            return false;
        }
        boolean success = this.teleportPlayer(player, lockedPlayerState.returnState().toArenaPosition());
        if (!success) {
            return false;
        }
        this.lockedPlayers.remove(playerId);
        this.applyCameraCommand(player, this.config.getThirdPersonOffCommand());
        player.sendMessage((Text)Text.literal((String)(String.valueOf(Formatting.GREEN) + "Returned to your previous position.")), false);
        return true;
    }

    private PlayerReturnState captureReturnState(ServerPlayerEntity player) {
        return new PlayerReturnState(player.getWorld().getRegistryKey().getValue().toString(), player.getX(), player.getY(), player.getZ(), player.getYaw(), player.getPitch());
    }

    private boolean teleportPlayer(ServerPlayerEntity player, ArenaMatchConfig.ArenaPosition position) {
        if (player == null || position == null || !position.isValid() || this.server == null) {
            return false;
        }
        ServerWorld targetLevel = this.resolveServerLevel(position.getDimension());
        if (targetLevel == null) {
            CobblemonChallenge.LOGGER.warn("Arena teleport failed: unresolved dimension {}", position.getDimension());
            return false;
        }
        if (this.teleportViaApi(player, targetLevel, position)) {
            this.settleTeleportedPlayer(player);
            return true;
        }
        String commandByUuid = String.format("execute in %s run tp %s %.4f %.4f %.4f %.2f %.2f", position.getDimension(), this.toUuidSelector(player.getUuid()), position.getX(), position.getY(), position.getZ(), Float.valueOf(position.getYaw()), Float.valueOf(position.getPitch()));
        if (this.runTeleportCommand(commandByUuid)) {
            this.settleTeleportedPlayer(player);
            return true;
        }
        String commandDirect = String.format("execute in %s run tp %s %.4f %.4f %.4f %.2f %.2f", position.getDimension(), player.getGameProfile().getName(), position.getX(), position.getY(), position.getZ(), Float.valueOf(position.getYaw()), Float.valueOf(position.getPitch()));
        if (this.runTeleportCommand(commandDirect)) {
            this.settleTeleportedPlayer(player);
            return true;
        }
        String commandAsSelf = String.format("execute as %s in %s run tp @s %.4f %.4f %.4f %.2f %.2f", player.getGameProfile().getName(), position.getDimension(), position.getX(), position.getY(), position.getZ(), Float.valueOf(position.getYaw()), Float.valueOf(position.getPitch()));
        if (this.runTeleportCommand(commandAsSelf)) {
            this.settleTeleportedPlayer(player);
            return true;
        }
        CobblemonChallenge.LOGGER.warn("Arena teleport failed for player {} to {} ({}, {}, {})", new Object[]{player.getGameProfile().getName(), position.getDimension(), position.getX(), position.getY(), position.getZ()});
        return this.isPlayerAtPosition(player, position);
    }

    private boolean isPlayerAtPosition(ServerPlayerEntity player, ArenaMatchConfig.ArenaPosition position) {
        if (player == null || position == null) {
            return false;
        }
        if (!this.sameDimension(player, position.getDimension())) {
            return false;
        }
        double distance = player.getPos().squaredDistanceTo(new Vec3d(position.getX(), position.getY(), position.getZ()));
        return distance <= 4.0;
    }

    private ServerWorld resolveServerLevel(String dimensionKey) {
        if (this.server == null || dimensionKey == null || dimensionKey.isBlank()) {
            return null;
        }
        Identifier dimensionId = Identifier.tryParse((String)dimensionKey);
        if (dimensionId == null) {
            return null;
        }
        RegistryKey levelKey = RegistryKey.of((RegistryKey)RegistryKeys.WORLD, (Identifier)dimensionId);
        return this.server.getWorld(levelKey);
    }

    private boolean teleportViaApi(ServerPlayerEntity player, ServerWorld targetLevel, ArenaMatchConfig.ArenaPosition position) {
        Method[] methods;
        for (Method method : methods = player.getClass().getMethods()) {
            Class<?>[] parameterTypes;
            if (!method.getName().equals("teleportTo") || (parameterTypes = method.getParameterTypes()).length < 6 || !parameterTypes[0].isAssignableFrom(targetLevel.getClass()) && !targetLevel.getClass().isAssignableFrom(parameterTypes[0])) continue;
            try {
                Object result;
                if (parameterTypes.length == 6) {
                    result = method.invoke(player, targetLevel, position.getX(), position.getY(), position.getZ(), Float.valueOf(position.getYaw()), Float.valueOf(position.getPitch()));
                } else if (parameterTypes.length == 7 && parameterTypes[6] == Boolean.TYPE) {
                    result = method.invoke(player, targetLevel, position.getX(), position.getY(), position.getZ(), Float.valueOf(position.getYaw()), Float.valueOf(position.getPitch()), false);
                } else if (parameterTypes.length == 7 && Set.class.isAssignableFrom(parameterTypes[4])) {
                    result = method.invoke(player, targetLevel, position.getX(), position.getY(), position.getZ(), Set.of(), Float.valueOf(position.getYaw()), Float.valueOf(position.getPitch()));
                } else {
                    if (parameterTypes.length != 8 || !Set.class.isAssignableFrom(parameterTypes[4])) continue;
                    result = method.invoke(player, targetLevel, position.getX(), position.getY(), position.getZ(), Set.of(), Float.valueOf(position.getYaw()), Float.valueOf(position.getPitch()), false);
                }
                if (result instanceof Boolean) {
                    Boolean booleanResult = (Boolean)result;
                    return booleanResult;
                }
                return true;
            }
            catch (Exception exception) {
                // empty catch block
            }
        }
        return false;
    }

    private void applyCameraCommand(ServerPlayerEntity player, String commandTemplate) {
        if (player == null || commandTemplate == null || commandTemplate.isBlank()) {
            return;
        }
        String command = commandTemplate.replace("%player%", player.getGameProfile().getName()).replace("%uuid%", player.getUuid().toString());
        this.runCommand(command);
    }

    private boolean runCommand(String command) {
        if (this.server == null || command == null || command.isBlank()) {
            return false;
        }
        try {
            String normalized = command.startsWith("/") ? command.substring(1) : command;
            int result = this.server.getCommandManager().getDispatcher().execute(normalized, this.server.getCommandSource().withLevel(4).withSilent());
            return result >= 0;
        }
        catch (Exception exception) {
            CobblemonChallenge.LOGGER.warn("Failed to run arena command: {}", command, exception);
            return false;
        }
    }

    private boolean runTeleportCommand(String command) {
        if (this.server == null || command == null || command.isBlank()) {
            return false;
        }
        try {
            String normalized = command.startsWith("/") ? command.substring(1) : command;
            int result = this.server.getCommandManager().getDispatcher().execute(normalized, this.server.getCommandSource().withLevel(4).withSilent());
            return result > 0;
        }
        catch (Exception exception) {
            CobblemonChallenge.LOGGER.warn("Failed to run teleport command: {}", command, exception);
            return false;
        }
    }

    private void settleTeleportedPlayer(ServerPlayerEntity player) {
        if (player == null) {
            return;
        }
        player.setVelocity(Vec3d.ZERO);
        player.fallDistance = 0.0f;
    }

    private boolean sameDimension(ServerPlayerEntity player, String dimensionKey) {
        return player.getWorld().getRegistryKey().getValue().toString().equals(dimensionKey);
    }

    private void sendCountdownMessage(ServerPlayerEntity player, int secondsRemaining) {
        String message = String.valueOf(Formatting.AQUA) + "Match found! " + String.valueOf(Formatting.WHITE) + "Teleporting to arena in " + String.valueOf(Formatting.GOLD) + secondsRemaining + String.valueOf(Formatting.WHITE) + " second(s)...";
        player.sendMessage((Text)Text.literal((String)message), true);
        if (secondsRemaining == Math.max(1, this.config.getCountdownSeconds()) || secondsRemaining <= 3) {
            player.sendMessage((Text)Text.literal((String)message));
        }
    }

    private String getBotBattleLabel(RankedBotMatchManager.BotChallengeRequest request) {
        return request != null && request.queueType() != null && request.queueType().isRanked() ? "ranked bot battle" : "bot battle";
    }

    private String toUuidSelector(UUID uuid) {
        if (uuid == null) {
            return "@a";
        }
        int mostHigh = (int)(uuid.getMostSignificantBits() >> 32);
        int mostLow = (int)uuid.getMostSignificantBits();
        int leastHigh = (int)(uuid.getLeastSignificantBits() >> 32);
        int leastLow = (int)uuid.getLeastSignificantBits();
        return String.format("@a[nbt={UUID:[I;%d,%d,%d,%d]}]", mostHigh, mostLow, leastHigh, leastLow);
    }

    private void applyTransitionEffects(ServerPlayerEntity player, int durationTicks) {
        if (player == null) {
            return;
        }
        int safeTicks = Math.max(20, durationTicks);
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.BLINDNESS, safeTicks, 0, false, false, true));
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, safeTicks, 4, false, false, true));
    }

    private ArenaMatchConfig loadConfig() {
        try {
            if (Files.notExists(CONFIG_PATH, new LinkOption[0]) && Files.exists(LEGACY_CONFIG_PATH, new LinkOption[0])) {
                Files.createDirectories(CONFIG_PATH.getParent(), new FileAttribute[0]);
                Files.move(LEGACY_CONFIG_PATH, CONFIG_PATH, new CopyOption[0]);
            }
            if (Files.notExists(CONFIG_PATH, new LinkOption[0])) {
                ArenaMatchConfig defaults = ArenaMatchConfig.defaultConfig();
                this.saveConfig(defaults);
                return defaults;
            }
            try (BufferedReader reader = Files.newBufferedReader(CONFIG_PATH, StandardCharsets.UTF_8)) {
                ArenaMatchConfig loaded = (ArenaMatchConfig)GSON.fromJson((Reader)reader, ArenaMatchConfig.class);
                if (loaded == null) {
                    loaded = ArenaMatchConfig.defaultConfig();
                }
                return loaded;
            }
        }
        catch (Exception exception) {
            CobblemonChallenge.LOGGER.error("Failed to load arena config, using defaults.", (Throwable)exception);
            return ArenaMatchConfig.defaultConfig();
        }
    }

    private synchronized void saveConfig() {
        this.saveConfig(this.config);
    }

    private void saveConfig(ArenaMatchConfig arenaMatchConfig) {
        try {
            Files.createDirectories(CONFIG_PATH.getParent(), new FileAttribute[0]);
            try (BufferedWriter writer = Files.newBufferedWriter(CONFIG_PATH, StandardCharsets.UTF_8, new OpenOption[0]);){
                GSON.toJson(arenaMatchConfig, (Appendable)writer);
            }
        }
        catch (Exception exception) {
            CobblemonChallenge.LOGGER.error("Failed to save arena config.", (Throwable)exception);
        }
    }

    private record PlayerReturnState(String dimension, double x, double y, double z, float yaw, float pitch) {
        private ArenaMatchConfig.ArenaPosition toArenaPosition() {
            return new ArenaMatchConfig.ArenaPosition(this.dimension, this.x, this.y, this.z, this.yaw, this.pitch);
        }
    }

    private record PendingArenaMatch(ChallengeCommand.ChallengeRequest request, int remainingSeconds, PlayerReturnState challengerReturnState, PlayerReturnState challengedReturnState, int teleportAttempts) {
        private PendingArenaMatch withRemainingSeconds(int newRemainingSeconds) {
            return new PendingArenaMatch(this.request, newRemainingSeconds, this.challengerReturnState, this.challengedReturnState, this.teleportAttempts);
        }

        private PendingArenaMatch withTeleportAttempts(int newTeleportAttempts) {
            return new PendingArenaMatch(this.request, this.remainingSeconds, this.challengerReturnState, this.challengedReturnState, newTeleportAttempts);
        }
    }

    private record PendingBotArenaMatch(RankedBotMatchManager.BotChallengeRequest request, int remainingSeconds, PlayerReturnState returnState, int teleportAttempts) {
        private PendingBotArenaMatch withRemainingSeconds(int newRemainingSeconds) {
            return new PendingBotArenaMatch(this.request, newRemainingSeconds, this.returnState, this.teleportAttempts);
        }

        private PendingBotArenaMatch withTeleportAttempts(int newTeleportAttempts) {
            return new PendingBotArenaMatch(this.request, this.remainingSeconds, this.returnState, newTeleportAttempts);
        }
    }

    private record LockedPlayerState(ArenaMatchConfig.ArenaPosition lockPosition, PlayerReturnState returnState) {
    }

    private record ActiveArenaMatch(UUID challengerId, UUID challengedId, long startedAtMillis) {
    }

    private record PendingReturnTeleport(int secondsRemaining, LockedPlayerState lockedState, int attempts) {
        private PendingReturnTeleport withSecondsRemaining(int nextSeconds) {
            return new PendingReturnTeleport(nextSeconds, this.lockedState, this.attempts);
        }
    }
}
