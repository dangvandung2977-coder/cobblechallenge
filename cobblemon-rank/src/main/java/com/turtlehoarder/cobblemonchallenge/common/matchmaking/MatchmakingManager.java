/*
 * Decompiled with CFR 0.152.
 */
package com.turtlehoarder.cobblemonchallenge.common.matchmaking;

import com.cobblemon.mod.common.Cobblemon;
import com.turtlehoarder.cobblemonchallenge.common.battle.ChallengeFormat;
import com.turtlehoarder.cobblemonchallenge.common.command.ChallengeCommand;
import com.turtlehoarder.cobblemonchallenge.common.rank.BattleQueueType;
import com.turtlehoarder.cobblemonchallenge.common.rank.CombatRank;
import com.turtlehoarder.cobblemonchallenge.common.rank.CombatRankConfig;
import com.turtlehoarder.cobblemonchallenge.common.rank.CombatRankManager;
import com.turtlehoarder.cobblemonchallenge.common.util.ChallengeUtil;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

public class MatchmakingManager {
    public static final MatchmakingManager INSTANCE = new MatchmakingManager();
    public static final long QUEUE_TIMEOUT_MILLIS = 180000L;
    private final Map<QueueKey, Deque<UUID>> queuedPlayers = new HashMap<QueueKey, Deque<UUID>>();
    private final Map<UUID, QueueKey> playerQueueStates = new HashMap<UUID, QueueKey>();
    private final Map<UUID, Long> queueJoinedAt = new HashMap<UUID, Long>();
    private final Map<UUID, Long> botEligibleAt = new HashMap<UUID, Long>();

    private MatchmakingManager() {
    }

    public synchronized QueueJoinResult joinQueue(ServerPlayerEntity player, ChallengeFormat format, BattleQueueType queueType, int level, boolean preview) {
        ServerPlayerEntity opponent;
        QueueKey currentQueue;
        ValidationResult validation = this.validatePlayer(player, format);
        if (!validation.isValid()) {
            return QueueJoinResult.failed(validation.message());
        }
        QueueKey desiredQueue = QueueKey.from(player, format, queueType, level, preview);
        if (desiredQueue.equals(currentQueue = this.playerQueueStates.get(player.getUuid()))) {
            return QueueJoinResult.alreadyQueued(desiredQueue);
        }
        this.removeFromQueue(player.getUuid());
        UUID opponentId = this.pollRandomOpponent(player.getUuid(), desiredQueue);
        if (opponentId != null && player.getServer() != null && (opponent = player.getServer().getPlayerManager().getPlayer(opponentId)) != null) {
            boolean started = ChallengeCommand.startQueuedMatch(player, opponent, level, preview, format, queueType);
            if (started) {
                return QueueJoinResult.matched(opponent.getGameProfile().getName(), desiredQueue);
            }
            return QueueJoinResult.failed("Unable to start match. Check arena configuration and try again.");
        }
        this.queuedPlayers.computeIfAbsent(desiredQueue, ignored -> new ArrayDeque()).addLast(player.getUuid());
        this.playerQueueStates.put(player.getUuid(), desiredQueue);
        this.queueJoinedAt.put(player.getUuid(), System.currentTimeMillis());
        this.trackBotEligibility(player.getUuid(), queueType);
        return QueueJoinResult.queued(desiredQueue);
    }

    public synchronized boolean removeFromQueue(UUID playerId) {
        QueueKey existingQueue = this.playerQueueStates.remove(playerId);
        this.queueJoinedAt.remove(playerId);
        this.botEligibleAt.remove(playerId);
        if (existingQueue == null) {
            return false;
        }
        Deque<UUID> queue = this.queuedPlayers.get(existingQueue);
        if (queue != null) {
            queue.remove(playerId);
            if (queue.isEmpty()) {
                this.queuedPlayers.remove(existingQueue);
            }
        }
        return true;
    }

    public synchronized QueueState getQueueState(UUID playerId) {
        QueueKey queueKey = this.playerQueueStates.get(playerId);
        if (queueKey == null) {
            return QueueState.notQueued();
        }
        Deque<UUID> queue = this.queuedPlayers.get(queueKey);
        int queuedCount = queue == null ? 0 : Math.max(0, queue.size() - 1);
        long joinedAt = this.queueJoinedAt.getOrDefault(playerId, System.currentTimeMillis());
        long remainingMillis = Math.max(0L, 180000L - (System.currentTimeMillis() - joinedAt));
        int remainingSeconds = (int)Math.ceil((double)remainingMillis / 1000.0);
        return QueueState.queued(queueKey, queuedCount, remainingSeconds);
    }

    public synchronized boolean isQueued(UUID playerId) {
        return this.playerQueueStates.containsKey(playerId);
    }

    public synchronized void tick(MinecraftServer server, long nowMillis) {
        if (server == null || this.playerQueueStates.isEmpty()) {
            return;
        }
        ArrayList<UUID> snapshot = new ArrayList<UUID>(this.playerQueueStates.keySet());
        for (UUID playerId : snapshot) {
            QueueKey queueKey = this.playerQueueStates.get(playerId);
            if (queueKey == null) continue;
            ServerPlayerEntity player = server.getPlayerManager().getPlayer(playerId);
            if (player == null) {
                this.removeFromQueue(playerId);
                continue;
            }
            if (ChallengeUtil.isPlayerInAnyBattle(player)) {
                this.removeFromQueue(playerId);
                player.sendMessage((Text)Text.literal((String)(String.valueOf(Formatting.RED) + "Matchmaking queue cancelled because you entered a battle.")), false);
                continue;
            }
            long joinedAt = this.queueJoinedAt.getOrDefault(playerId, nowMillis);
            long elapsed = Math.max(0L, nowMillis - joinedAt);
            long remainingMillis = 180000L - elapsed;
            if (remainingMillis <= 0L) {
                this.removeFromQueue(playerId);
                player.sendMessage((Text)Text.literal((String)(String.valueOf(Formatting.RED) + "Matchmaking queue expired after 3:00 and was cancelled automatically.")), false);
                continue;
            }
            int waitingOpponents = this.getWaitingOpponents(queueKey);
            Long botReadyAt = this.botEligibleAt.get(playerId);
            if (queueKey.queueType().isRanked() && botReadyAt != null && nowMillis >= botReadyAt && waitingOpponents == 0 && RankedBotMatchManager.INSTANCE.tryStartBotFallback(player, queueKey, nowMillis)) {
                continue;
            }
            String modeLabel = this.getModeLabel(queueKey.format());
            String formatLabel = this.getFormatLabel(queueKey.format());
            player.sendMessage((Text)Text.literal((String)(String.valueOf(Formatting.AQUA) + "Queue: " + String.valueOf(Formatting.WHITE) + modeLabel + String.valueOf(Formatting.GRAY) + " | " + String.valueOf(Formatting.WHITE) + formatLabel + String.valueOf(Formatting.GRAY) + " | " + queueKey.queueType().getDisplayName() + String.valueOf(Formatting.GRAY) + " | waiting: " + waitingOpponents + String.valueOf(Formatting.GRAY) + " | left " + this.formatDuration(remainingMillis))), true);
        }
    }

    public synchronized void clearAll() {
        this.queuedPlayers.clear();
        this.playerQueueStates.clear();
        this.queueJoinedAt.clear();
        this.botEligibleAt.clear();
    }

    private void trackBotEligibility(UUID playerId, BattleQueueType queueType) {
        if (playerId == null || queueType == null || !queueType.isRanked()) {
            this.botEligibleAt.remove(playerId);
            return;
        }
        CombatRankConfig config = CombatRankManager.INSTANCE.getConfig();
        if (config == null || !config.getBotFallbackConfig().isEnabled()) {
            this.botEligibleAt.remove(playerId);
            return;
        }
        CombatRankConfig.BotFallbackConfig botConfig = config.getBotFallbackConfig();
        int minSeconds = Math.max(0, botConfig.getWaitMinSeconds());
        int maxSeconds = Math.max(minSeconds, botConfig.getWaitMaxSeconds());
        int waitSeconds = minSeconds == maxSeconds ? minSeconds : ThreadLocalRandom.current().nextInt(minSeconds, maxSeconds + 1);
        this.botEligibleAt.put(playerId, System.currentTimeMillis() + (long)waitSeconds * 1000L);
    }

    private UUID pollRandomOpponent(UUID requesterId, QueueKey queueKey) {
        Deque<UUID> queue = this.queuedPlayers.get(queueKey);
        if (queue == null || queue.isEmpty()) {
            return null;
        }
        queue.removeIf(candidateId -> {
            if (candidateId.equals(requesterId)) {
                return true;
            }
            QueueKey state = this.playerQueueStates.get(candidateId);
            return !queueKey.equals(state);
        });
        if (queue.isEmpty()) {
            this.queuedPlayers.remove(queueKey);
            return null;
        }
        ArrayList<UUID> candidates = new ArrayList<UUID>(queue);
        UUID selectedOpponent = (UUID)candidates.get(ThreadLocalRandom.current().nextInt(candidates.size()));
        queue.remove(selectedOpponent);
        this.playerQueueStates.remove(selectedOpponent);
        this.queueJoinedAt.remove(selectedOpponent);
        this.botEligibleAt.remove(selectedOpponent);
        if (queue.isEmpty()) {
            this.queuedPlayers.remove(queueKey);
        }
        return selectedOpponent;
    }

    private ValidationResult validatePlayer(ServerPlayerEntity player, ChallengeFormat format) {
        for (ChallengeCommand.ChallengeRequest request : ChallengeCommand.CHALLENGE_REQUESTS.values()) {
            UUID playerId = player.getUuid();
            if (!request.challengerPlayer().getUuid().equals(playerId) && !request.challengedPlayer().getUuid().equals(playerId)) continue;
            return ValidationResult.fail("Cannot queue while you have a pending challenge request.");
        }
        if (ChallengeUtil.isPlayerInAnyBattle(player)) {
            return ValidationResult.fail("Cannot queue while in battle.");
        }
        int occupiedPokemon = Cobblemon.INSTANCE.getStorage().getParty(player).occupied();
        if (occupiedPokemon == 0) {
            return ValidationResult.fail("Cannot queue while you have no pokemon!");
        }
        if (occupiedPokemon < format.getTotalPokemonSelected()) {
            return ValidationResult.fail("You don't have enough pokemon for this format!");
        }
        return ValidationResult.success();
    }

    private int getWaitingOpponents(QueueKey queueKey) {
        Deque<UUID> queue = this.queuedPlayers.get(queueKey);
        if (queue == null || queue.isEmpty()) {
            return 0;
        }
        return Math.max(0, queue.size() - 1);
    }

    private String formatDuration(long millis) {
        long totalSeconds = Math.max(0L, millis / 1000L);
        long minutes = totalSeconds / 60L;
        long seconds = totalSeconds % 60L;
        return String.format("%d:%02d", minutes, seconds);
    }

    private String getModeLabel(ChallengeFormat format) {
        return format.name().startsWith("STANDARD_DOUBLES") ? "Duos" : "Solo";
    }

    private String getFormatLabel(ChallengeFormat format) {
        String title = format.getTitle();
        if (title.toLowerCase().startsWith("doubles ")) {
            return title.substring("doubles ".length());
        }
        return title;
    }

    private record ValidationResult(boolean isValid, String message) {
        private static ValidationResult success() {
            return new ValidationResult(true, "");
        }

        private static ValidationResult fail(String message) {
            return new ValidationResult(false, message);
        }
    }

    public record QueueJoinResult(boolean success, boolean matched, boolean alreadyQueued, String message, String opponentName, QueueKey queue) {
        private static QueueJoinResult queued(QueueKey queue) {
            return new QueueJoinResult(true, false, false, "", "", queue);
        }

        private static QueueJoinResult matched(String opponentName, QueueKey queue) {
            return new QueueJoinResult(true, true, false, "", opponentName, queue);
        }

        private static QueueJoinResult alreadyQueued(QueueKey queue) {
            return new QueueJoinResult(true, false, true, "", "", queue);
        }

        private static QueueJoinResult failed(String message) {
            return new QueueJoinResult(false, false, false, message, "", null);
        }
    }

    public record QueueKey(ChallengeFormat format, BattleQueueType queueType, int level, boolean preview, String dimensionKey, CombatRank rankedMatchRank) {
        public static QueueKey from(ServerPlayerEntity player, ChallengeFormat format, BattleQueueType queueType, int level, boolean preview) {
            CombatRank rankedMatchRank = queueType != null && queueType.isRanked() ? CombatRankManager.INSTANCE.getRankForQueue(player, format) : null;
            return new QueueKey(format, queueType, level, preview, player.getWorld().getRegistryKey().getValue().toString(), rankedMatchRank);
        }
    }

    public record QueueState(boolean queued, QueueKey queue, int waitingOpponents, int secondsRemaining) {
        private static QueueState notQueued() {
            return new QueueState(false, null, 0, 0);
        }

        private static QueueState queued(QueueKey queue, int waitingOpponents, int secondsRemaining) {
            return new QueueState(true, queue, waitingOpponents, secondsRemaining);
        }
    }
}
