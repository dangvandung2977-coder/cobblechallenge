/*
 * Decompiled with CFR 0.152.
 */
package com.turtlehoarder.cobblemonchallenge.common.rank;

import com.turtlehoarder.cobblemonchallenge.common.CobblemonChallenge;
import com.turtlehoarder.cobblemonchallenge.common.CobblemonChallengeCommonInterface;
import com.turtlehoarder.cobblemonchallenge.common.battle.ChallengeFormat;
import com.turtlehoarder.cobblemonchallenge.common.command.ChallengeCommand;
import com.turtlehoarder.cobblemonchallenge.common.economy.CobbleDollarsEconomyService;
import com.turtlehoarder.cobblemonchallenge.common.economy.EconomyService;
import com.turtlehoarder.cobblemonchallenge.common.rank.CombatRank;
import com.turtlehoarder.cobblemonchallenge.common.rank.CombatRankConfig;
import com.turtlehoarder.cobblemonchallenge.common.rank.CombatRankItemReward;
import com.turtlehoarder.cobblemonchallenge.common.rank.CombatRankPlayerData;
import com.turtlehoarder.cobblemonchallenge.common.rank.CombatRankStorage;
import com.turtlehoarder.cobblemonchallenge.common.rank.RankedBattleContext;
import com.turtlehoarder.cobblemonchallenge.common.rank.RankedBattleOutcome;
import com.turtlehoarder.cobblemonchallenge.common.rank.RankedBattleResult;
import com.turtlehoarder.cobblemonchallenge.common.rank.SeasonStats;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.item.Item;
import net.minecraft.item.ItemConvertible;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.scoreboard.ServerScoreboard;
import net.minecraft.scoreboard.Team;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.text.TextColor;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.WorldSavePath;

public class CombatRankManager {
    public static final CombatRankManager INSTANCE = new CombatRankManager();
    private static final String DATA_FILE_NAME = "cobblemonchallenge-combatrank.json";
    private final Map<UUID, RankedBattleContext> battleContexts = new ConcurrentHashMap<UUID, RankedBattleContext>();
    private final Map<String, Long> lastRankedPairBattle = new ConcurrentHashMap<String, Long>();
    private final EconomyService economyService = new CobbleDollarsEconomyService();
    private CombatRankConfig config;
    private CombatRankStorage storage = new CombatRankStorage();
    private MinecraftServer server;
    private Path storagePath;

    private CombatRankManager() {
    }

    public void configure(CobblemonChallengeCommonInterface implementation) {
        this.config = CombatRankConfig.from(implementation);
    }

    public void onServerStarted(MinecraftServer minecraftServer) {
        this.server = minecraftServer;
        if (this.config == null) {
            return;
        }
        this.storagePath = minecraftServer.getSavePath(WorldSavePath.ROOT).resolve("data").resolve(DATA_FILE_NAME);
        this.storage = CombatRankStorage.load(this.storagePath, CobblemonChallenge.LOGGER, this.config);
        this.normalizeLoadedRanks();
        minecraftServer.getPlayerManager().getPlayerList().forEach(this::onPlayerJoin);
    }

    public void onServerStopping() {
        this.save();
        this.battleContexts.clear();
        this.lastRankedPairBattle.clear();
        this.server = null;
    }

    public void reloadConfig(CobblemonChallengeCommonInterface implementation) {
        this.configure(implementation);
        this.normalizeLoadedRanks();
        if (this.server != null) {
            this.server.getPlayerManager().getPlayerList().forEach(this::onPlayerJoin);
        }
        this.save();
    }

    public CombatRankConfig getConfig() {
        return this.config;
    }

    public CombatRank getRankForQueue(ServerPlayerEntity player, ChallengeFormat format) {
        if (player == null || this.config == null) {
            return CombatRank.BRONZE;
        }
        CombatRankPlayerData playerData = this.storage.getOrCreate(player.getUuid(), this.config);
        playerData.initializeModes(this.config.getDefaultElo(), this.config.resolveRank(this.config.getDefaultElo()));
        return this.config.resolveRank(playerData.getModeElo(this.isDuoFormat(format)));
    }

    public int getEloForQueue(ServerPlayerEntity player, ChallengeFormat format) {
        if (player == null || this.config == null) {
            return 0;
        }
        CombatRankPlayerData playerData = this.storage.getOrCreate(player.getUuid(), this.config);
        playerData.initializeModes(this.config.getDefaultElo(), this.config.resolveRank(this.config.getDefaultElo()));
        return playerData.getModeElo(this.isDuoFormat(format));
    }

    public CombatRankPlayerData getPlayerData(UUID playerId) {
        if (this.config == null) {
            return null;
        }
        CombatRankPlayerData playerData = this.storage.getOrCreate(playerId, this.config);
        playerData.initializeModes(this.config.getDefaultElo(), this.config.resolveRank(this.config.getDefaultElo()));
        return playerData;
    }

    public String getDisplayRankName(CombatRank rank) {
        return this.config == null ? rank.getDisplayName() : this.config.getRankTag(rank);
    }

    public Formatting getDisplayRankColor(CombatRank rank) {
        return this.config == null ? rank.getColor() : this.config.getRankColor(rank);
    }

    public Text getDisplayRankComponent(CombatRank rank) {
        CombatRank safeRank;
        CombatRank combatRank = safeRank = rank == null ? CombatRank.BRONZE : rank;
        if (this.config == null) {
            return Text.literal((String)safeRank.getDisplayName()).formatted(new Formatting[]{safeRank.getColor(), Formatting.BOLD});
        }
        String icon = this.config.getRankIcon(safeRank).trim();
        String displayName = this.config.getRankDisplayName(safeRank);
        MutableText result = Text.empty();
        if (!icon.isEmpty()) {
            Integer iconColor;
            Integer n = iconColor = this.config.getRankGradient(safeRank).isEmpty() ? null : this.config.getRankGradient(safeRank).get(0);
            if (iconColor == null) {
                Integer fallback = this.config.getRankColor(safeRank).getColorValue();
                iconColor = fallback == null ? 0xFFFFFF : fallback;
            }
            int iconColorValue = iconColor;
            result.append((Text)Text.literal((String)(icon + " ")).styled(style -> style.withBold(Boolean.valueOf(true)).withColor(TextColor.fromRgb((int)iconColorValue))));
        }
        result.append(this.buildGradientBoldText(displayName, this.config.getRankGradient(safeRank)));
        return result;
    }

    public Text getBracketedRankComponent(CombatRank rank) {
        MutableText wrapper = Text.literal((String)"[").formatted(new Formatting[]{Formatting.GRAY, Formatting.BOLD});
        wrapper.append(this.getDisplayRankComponent(rank));
        wrapper.append((Text)Text.literal((String)"] ").formatted(new Formatting[]{Formatting.GRAY, Formatting.BOLD}));
        return wrapper;
    }

    public void onPlayerJoin(ServerPlayerEntity player) {
        if (this.config == null) {
            return;
        }
        CombatRankPlayerData data = this.storage.getOrCreate(player.getUuid(), this.config);
        data.initializeModes(this.config.getDefaultElo(), this.config.resolveRank(this.config.getDefaultElo()));
        this.applyChatPrefix(player, data.getCurrentRankEnum());
    }

    public void registerBattleContext(UUID battleId, ChallengeCommand.ChallengeRequest request) {
        if (request == null || battleId == null) {
            return;
        }
        this.battleContexts.put(battleId, new RankedBattleContext(battleId, request.challengerPlayer().getUuid(), request.challengedPlayer().getUuid(), request.queueType(), request.format().name(), System.currentTimeMillis()));
    }

    public void registerBotBattleContext(UUID battleId, UUID playerId, BattleQueueType queueType, String formatName, CombatRank botRank, int botElo, String botName, double winMultiplier, double lossMultiplier) {
        if (battleId == null || playerId == null || queueType == null || formatName == null) {
            return;
        }
        this.battleContexts.put(battleId, new RankedBattleContext(battleId, playerId, null, queueType, formatName, System.currentTimeMillis(), RankedOpponentType.BOT, botName == null ? "Ranked Bot" : botName, botRank == null ? CombatRank.BRONZE : botRank, Math.max(0, botElo), Math.max(0.0, winMultiplier), Math.max(0.0, lossMultiplier)));
    }

    public RankedBattleContext removeBattleContext(UUID battleId) {
        return this.battleContexts.remove(battleId);
    }

    public RankedBattleOutcome applyRankedResult(ServerPlayerEntity winner, ServerPlayerEntity loser, RankedBattleContext context) {
        if (winner == null || loser == null || context == null || this.config == null) {
            return null;
        }
        return this.applyRankedResultInternal(winner, loser, context, false);
    }

    public RankedBattleOutcome applyRankedForfeit(ServerPlayerEntity winner, ServerPlayerEntity loser, RankedBattleContext context) {
        if (winner == null || loser == null || context == null || this.config == null || !context.isRanked()) {
            return null;
        }
        return this.applyRankedResultInternal(winner, loser, context, true);
    }

    public RankedBattleResult applyRankedBotResult(ServerPlayerEntity player, boolean won, RankedBattleContext context) {
        if (player == null || context == null || this.config == null || !context.isRanked() || !context.isBotBattle()) {
            return null;
        }
        boolean duoLadder = this.isDuoLadder(context);
        String ladderName = duoLadder ? "Duo Bot" : "Solo Bot";
        CombatRankPlayerData playerData = this.storage.getOrCreate(player.getUuid(), this.config);
        playerData.initializeModes(this.config.getDefaultElo(), this.config.resolveRank(this.config.getDefaultElo()));
        CombatRank oldOverallRank = this.config.resolveRank(playerData.getElo());
        int oldElo = playerData.getModeElo(duoLadder);
        CombatRank oldRank = this.config.resolveRank(oldElo);
        String antiAbuseReason = this.validateRankedBotBattle(context, playerData, duoLadder, won);
        if (antiAbuseReason != null) {
            return new RankedBattleResult(ladderName, 0, oldElo, oldElo, oldRank, oldRank, 0L, 0, false, antiAbuseReason);
        }
        int opponentElo = context.botElo() > 0 ? context.botElo() : oldElo;
        int rawDelta = this.calculateEloDelta(oldElo, opponentElo, won);
        double multiplier = won ? context.botWinMultiplier() : context.botLossMultiplier();
        int delta = (int)Math.round((double)rawDelta * multiplier);
        if (won && delta < 1) {
            delta = 1;
        }
        if (!won && delta > -1) {
            delta = -1;
        }
        playerData.setModeElo(duoLadder, oldElo + delta);
        if (won) {
            playerData.incrementModeWins(duoLadder);
            playerData.incrementBotDailyWins(this.getBotDailyWinKey(duoLadder));
            playerData.getSeasonStats(this.config.getSeasonId()).onWin(delta);
        } else {
            playerData.incrementModeLosses(duoLadder);
            playerData.getSeasonStats(this.config.getSeasonId()).onLoss(delta);
        }
        int newElo = playerData.getModeElo(duoLadder);
        CombatRank newRank = this.config.resolveRank(newElo);
        playerData.setModeCurrentRank(duoLadder, newRank);
        if (playerData.getModeHighestRank(duoLadder).ordinal() < newRank.ordinal()) {
            playerData.setModeHighestRank(duoLadder, newRank);
        }
        CombatRank newOverallRank = this.config.resolveRank(playerData.getElo());
        RewardGrantResult reward = won ? this.grantRankRewards(player, playerData, oldOverallRank, newOverallRank) : new RewardGrantResult(0L, 0, true);
        if (newOverallRank.ordinal() > oldOverallRank.ordinal()) {
            this.broadcastRankUp(player, newOverallRank);
        }
        this.applyChatPrefix(player, playerData.getCurrentRankEnum());
        this.save();
        return new RankedBattleResult(ladderName, delta, oldElo, newElo, oldRank, newRank, reward.money(), reward.items(), true, "");
    }

    public CombatRankPlayerData setElo(ServerPlayerEntity player, int eloValue) {
        if (this.config == null) {
            return null;
        }
        CombatRankPlayerData playerData = this.storage.getOrCreate(player.getUuid(), this.config);
        playerData.initializeModes(this.config.getDefaultElo(), this.config.resolveRank(this.config.getDefaultElo()));
        int clamped = Math.max(0, eloValue);
        CombatRank rank = this.config.resolveRank(clamped);
        playerData.setModeElo(false, clamped);
        playerData.setModeElo(true, clamped);
        playerData.setModeCurrentRank(false, rank);
        playerData.setModeCurrentRank(true, rank);
        if (playerData.getModeHighestRank(false).ordinal() < rank.ordinal()) {
            playerData.setModeHighestRank(false, rank);
        }
        if (playerData.getModeHighestRank(true).ordinal() < rank.ordinal()) {
            playerData.setModeHighestRank(true, rank);
        }
        this.applyChatPrefix(player, playerData.getCurrentRankEnum());
        this.save();
        return playerData;
    }

    public CombatRankPlayerData addElo(ServerPlayerEntity player, int eloValue) {
        if (this.config == null) {
            return null;
        }
        CombatRankPlayerData playerData = this.storage.getOrCreate(player.getUuid(), this.config);
        playerData.initializeModes(this.config.getDefaultElo(), this.config.resolveRank(this.config.getDefaultElo()));
        int newSoloElo = Math.max(0, playerData.getModeElo(false) + eloValue);
        int newDuoElo = Math.max(0, playerData.getModeElo(true) + eloValue);
        playerData.setModeElo(false, newSoloElo);
        playerData.setModeElo(true, newDuoElo);
        CombatRank soloRank = this.config.resolveRank(newSoloElo);
        CombatRank duoRank = this.config.resolveRank(newDuoElo);
        playerData.setModeCurrentRank(false, soloRank);
        playerData.setModeCurrentRank(true, duoRank);
        if (playerData.getModeHighestRank(false).ordinal() < soloRank.ordinal()) {
            playerData.setModeHighestRank(false, soloRank);
        }
        if (playerData.getModeHighestRank(true).ordinal() < duoRank.ordinal()) {
            playerData.setModeHighestRank(true, duoRank);
        }
        this.applyChatPrefix(player, playerData.getCurrentRankEnum());
        this.save();
        return playerData;
    }

    public CombatRankPlayerData setRank(ServerPlayerEntity player, CombatRank rank) {
        if (this.config == null) {
            return null;
        }
        CombatRankPlayerData playerData = this.storage.getOrCreate(player.getUuid(), this.config);
        playerData.initializeModes(this.config.getDefaultElo(), this.config.resolveRank(this.config.getDefaultElo()));
        int minimumElo = this.config.getMinimumEloForRank(rank);
        playerData.setModeElo(false, minimumElo);
        playerData.setModeElo(true, minimumElo);
        playerData.setModeCurrentRank(false, rank);
        playerData.setModeCurrentRank(true, rank);
        if (playerData.getModeHighestRank(false).ordinal() < rank.ordinal()) {
            playerData.setModeHighestRank(false, rank);
        }
        if (playerData.getModeHighestRank(true).ordinal() < rank.ordinal()) {
            playerData.setModeHighestRank(true, rank);
        }
        this.applyChatPrefix(player, playerData.getCurrentRankEnum());
        this.save();
        return playerData;
    }

    public CombatRankPlayerData reset(ServerPlayerEntity player) {
        if (this.config == null) {
            return null;
        }
        CombatRank startingRank = this.config.resolveRank(this.config.getDefaultElo());
        CombatRankPlayerData playerData = new CombatRankPlayerData(player.getUuid().toString(), this.config.getDefaultElo(), startingRank);
        playerData.initializeModes(this.config.getDefaultElo(), startingRank);
        this.storage.entries().put(player.getUuid(), playerData);
        this.applyChatPrefix(player, playerData.getCurrentRankEnum());
        this.save();
        return playerData;
    }

    public CombatRankPlayerData rankUp(ServerPlayerEntity player) {
        if (this.config == null) {
            return null;
        }
        CombatRankPlayerData playerData = this.storage.getOrCreate(player.getUuid(), this.config);
        playerData.initializeModes(this.config.getDefaultElo(), this.config.resolveRank(this.config.getDefaultElo()));
        CombatRank currentRank = playerData.getCurrentRankEnum();
        CombatRank nextRank = currentRank.next();
        if (nextRank == null) {
            return playerData;
        }
        int targetElo = this.config.getMinimumEloForRank(nextRank);
        playerData.setModeElo(false, targetElo);
        playerData.setModeElo(true, targetElo);
        playerData.setModeCurrentRank(false, nextRank);
        playerData.setModeCurrentRank(true, nextRank);
        if (playerData.getModeHighestRank(false).ordinal() < nextRank.ordinal()) {
            playerData.setModeHighestRank(false, nextRank);
        }
        if (playerData.getModeHighestRank(true).ordinal() < nextRank.ordinal()) {
            playerData.setModeHighestRank(true, nextRank);
        }
        this.grantRankRewards(player, playerData, currentRank, nextRank);
        this.broadcastRankUp(player, nextRank);
        this.applyChatPrefix(player, playerData.getCurrentRankEnum());
        this.save();
        return playerData;
    }

    public List<LeaderboardEntry> getLeaderboard(int limit) {
        if (this.config == null) {
            return List.of();
        }
        int boundedLimit = Math.max(1, Math.min(50, limit));
        ArrayList<LeaderboardEntry> entries = new ArrayList<LeaderboardEntry>();
        for (Map.Entry<UUID, CombatRankPlayerData> entry : this.storage.entries().entrySet()) {
            CombatRankPlayerData data = entry.getValue();
            data.initializeModes(this.config.getDefaultElo(), this.config.resolveRank(this.config.getDefaultElo()));
            UUID playerId = entry.getKey();
            ServerPlayerEntity onlinePlayer = this.server == null ? null : this.server.getPlayerManager().getPlayer(playerId);
            String playerName = onlinePlayer != null ? onlinePlayer.getGameProfile().getName() : this.shortUuid(playerId);
            CombatRank rank = this.config.resolveRank(data.getElo());
            entries.add(new LeaderboardEntry(playerId, playerName, data.getElo(), rank, data.getWins(), data.getLosses()));
        }
        entries.sort(Comparator.comparingInt(LeaderboardEntry::elo).reversed().thenComparing(Comparator.comparingInt(LeaderboardEntry::wins).reversed()).thenComparing(LeaderboardEntry::playerName));
        if (entries.size() > boundedLimit) {
            return new ArrayList<LeaderboardEntry>(entries.subList(0, boundedLimit));
        }
        return entries;
    }

    public ClaimRewardsResult claimAvailableRewards(ServerPlayerEntity player) {
        if (this.config == null || this.server == null) {
            return new ClaimRewardsResult(0L, 0, 0);
        }
        CombatRankPlayerData playerData = this.storage.getOrCreate(player.getUuid(), this.config);
        playerData.initializeModes(this.config.getDefaultElo(), this.config.resolveRank(this.config.getDefaultElo()));
        CombatRank currentRank = this.config.resolveRank(playerData.getElo());
        long totalReward = 0L;
        int totalItems = 0;
        int claimedRanks = 0;
        for (CombatRank rank : CombatRank.values()) {
            RewardGrantResult rewardGrant;
            RewardStatus status = this.getRewardStatus(playerData, currentRank, rank);
            if (status != RewardStatus.CLAIMABLE || !(rewardGrant = this.grantRewardForRank(player, rank)).success()) continue;
            playerData.markRewardClaimed(rank);
            ++claimedRanks;
            totalReward += rewardGrant.money();
            totalItems += rewardGrant.items();
        }
        if (claimedRanks > 0) {
            this.save();
        }
        return new ClaimRewardsResult(totalReward, totalItems, claimedRanks);
    }

    public RewardStatus getRewardStatus(CombatRankPlayerData playerData, CombatRank rank) {
        if (playerData == null || this.config == null) {
            return RewardStatus.LOCKED;
        }
        playerData.initializeModes(this.config.getDefaultElo(), this.config.resolveRank(this.config.getDefaultElo()));
        CombatRank currentRank = this.config.resolveRank(playerData.getElo());
        return this.getRewardStatus(playerData, currentRank, rank);
    }

    private RewardStatus getRewardStatus(CombatRankPlayerData playerData, CombatRank currentRank, CombatRank rank) {
        if (playerData.hasClaimedReward(rank)) {
            return RewardStatus.CLAIMED;
        }
        if (rank.ordinal() > currentRank.ordinal()) {
            return RewardStatus.LOCKED;
        }
        if (!this.isRewardDefinitionValid(rank)) {
            return RewardStatus.UNAVAILABLE;
        }
        return RewardStatus.CLAIMABLE;
    }

    public void save() {
        if (this.storagePath == null) {
            return;
        }
        this.storage.save(this.storagePath, CobblemonChallenge.LOGGER);
    }

    private RankedBattleOutcome applyRankedResultInternal(ServerPlayerEntity winner, ServerPlayerEntity loser, RankedBattleContext context, boolean bypassAntiAbuse) {
        String antiAbuseReason;
        if (winner == null || loser == null || context == null || this.config == null) {
            return null;
        }
        boolean duoLadder = this.isDuoLadder(context);
        String ladderName = duoLadder ? "Duo" : "Solo";
        CombatRankPlayerData winnerData = this.storage.getOrCreate(winner.getUuid(), this.config);
        CombatRankPlayerData loserData = this.storage.getOrCreate(loser.getUuid(), this.config);
        winnerData.initializeModes(this.config.getDefaultElo(), this.config.resolveRank(this.config.getDefaultElo()));
        loserData.initializeModes(this.config.getDefaultElo(), this.config.resolveRank(this.config.getDefaultElo()));
        CombatRank winnerOldOverallRank = this.config.resolveRank(winnerData.getElo());
        CombatRank loserOldOverallRank = this.config.resolveRank(loserData.getElo());
        int winnerOldElo = winnerData.getModeElo(duoLadder);
        int loserOldElo = loserData.getModeElo(duoLadder);
        CombatRank winnerOldRank = this.config.resolveRank(winnerOldElo);
        CombatRank loserOldRank = this.config.resolveRank(loserOldElo);
        if (!bypassAntiAbuse && (antiAbuseReason = this.validateRankedBattle(context, winner.getUuid(), loser.getUuid())) != null) {
            RankedBattleResult winnerResult = new RankedBattleResult(ladderName, 0, winnerOldElo, winnerOldElo, winnerOldRank, winnerOldRank, 0L, 0, false, antiAbuseReason);
            RankedBattleResult loserResult = new RankedBattleResult(ladderName, 0, loserOldElo, loserOldElo, loserOldRank, loserOldRank, 0L, 0, false, antiAbuseReason);
            return new RankedBattleOutcome(winnerResult, loserResult);
        }
        int winnerDelta = this.calculateEloDelta(winnerOldElo, loserOldElo, true);
        int loserDelta = this.calculateEloDelta(loserOldElo, winnerOldElo, false);
        winnerData.setModeElo(duoLadder, winnerOldElo + winnerDelta);
        loserData.setModeElo(duoLadder, loserOldElo + loserDelta);
        winnerData.incrementModeWins(duoLadder);
        loserData.incrementModeLosses(duoLadder);
        SeasonStats winnerSeasonStats = winnerData.getSeasonStats(this.config.getSeasonId());
        winnerSeasonStats.onWin(winnerDelta);
        SeasonStats loserSeasonStats = loserData.getSeasonStats(this.config.getSeasonId());
        loserSeasonStats.onLoss(loserDelta);
        int winnerNewElo = winnerData.getModeElo(duoLadder);
        int loserNewElo = loserData.getModeElo(duoLadder);
        CombatRank winnerNewRank = this.config.resolveRank(winnerNewElo);
        CombatRank loserNewRank = this.config.resolveRank(loserNewElo);
        winnerData.setModeCurrentRank(duoLadder, winnerNewRank);
        loserData.setModeCurrentRank(duoLadder, loserNewRank);
        if (winnerData.getModeHighestRank(duoLadder).ordinal() < winnerNewRank.ordinal()) {
            winnerData.setModeHighestRank(duoLadder, winnerNewRank);
        }
        if (loserData.getModeHighestRank(duoLadder).ordinal() < loserNewRank.ordinal()) {
            loserData.setModeHighestRank(duoLadder, loserNewRank);
        }
        CombatRank winnerNewOverallRank = this.config.resolveRank(winnerData.getElo());
        CombatRank loserNewOverallRank = this.config.resolveRank(loserData.getElo());
        RewardGrantResult winnerReward = this.grantRankRewards(winner, winnerData, winnerOldOverallRank, winnerNewOverallRank);
        if (winnerNewOverallRank.ordinal() > winnerOldOverallRank.ordinal()) {
            this.broadcastRankUp(winner, winnerNewOverallRank);
        }
        this.applyChatPrefix(winner, winnerData.getCurrentRankEnum());
        this.applyChatPrefix(loser, loserData.getCurrentRankEnum());
        this.save();
        RankedBattleResult winnerResult = new RankedBattleResult(ladderName, winnerDelta, winnerOldElo, winnerNewElo, winnerOldRank, winnerNewRank, winnerReward.money(), winnerReward.items(), true, "");
        RankedBattleResult loserResult = new RankedBattleResult(ladderName, loserDelta, loserOldElo, loserNewElo, loserOldRank, loserNewRank, 0L, 0, true, "");
        return new RankedBattleOutcome(winnerResult, loserResult);
    }

    private boolean isDuoLadder(RankedBattleContext context) {
        if (context == null || context.formatName() == null) {
            return false;
        }
        return context.formatName().startsWith("STANDARD_DOUBLES");
    }

    private boolean isDuoFormat(ChallengeFormat format) {
        return format != null && format.name().startsWith("STANDARD_DOUBLES");
    }

    private int calculateEloDelta(int playerElo, int opponentElo, boolean isWinner) {
        double expected = 1.0 / (1.0 + Math.pow(10.0, (double)(opponentElo - playerElo) / 400.0));
        double actual = isWinner ? 1.0 : 0.0;
        int base = isWinner ? this.config.getEloWinBase() : this.config.getEloLossBase();
        int delta = (int)Math.round((double)base * (actual - expected));
        if (isWinner && delta < 1) {
            return 1;
        }
        if (!isWinner && delta > -1) {
            return -1;
        }
        return delta;
    }

    private String validateRankedBattle(RankedBattleContext context, UUID playerA, UUID playerB) {
        if (!context.isRanked()) {
            return "Battle is not ranked.";
        }
        if (!this.config.isEnabled()) {
            return "Combat Rank is disabled by config.";
        }
        if (!this.config.isAntiAbuseEnabled()) {
            return null;
        }
        long now = System.currentTimeMillis();
        long battleDurationSeconds = Math.max(0L, (now - context.startedAtMillis()) / 1000L);
        if (battleDurationSeconds < (long)this.config.getMinRankedBattleSeconds()) {
            return "Ranked ELO ignored by anti-abuse (battle too short).";
        }
        String pairKey = this.getPairKey(playerA, playerB);
        Long previousBattleTime = this.lastRankedPairBattle.get(pairKey);
        long cooldownMillis = (long)this.config.getSameOpponentCooldownSeconds() * 1000L;
        if (previousBattleTime != null && cooldownMillis > 0L && now - previousBattleTime < cooldownMillis) {
            return "Ranked ELO ignored by anti-abuse (same opponent cooldown).";
        }
        this.lastRankedPairBattle.put(pairKey, now);
        return null;
    }

    private String validateRankedBotBattle(RankedBattleContext context, CombatRankPlayerData playerData, boolean duoLadder, boolean won) {
        if (!context.isRanked()) {
            return "Battle is not ranked.";
        }
        if (!this.config.isEnabled()) {
            return "Combat Rank is disabled by config.";
        }
        if (this.config.isAntiAbuseEnabled()) {
            long now = System.currentTimeMillis();
            long battleDurationSeconds = Math.max(0L, (now - context.startedAtMillis()) / 1000L);
            if (battleDurationSeconds < (long)this.config.getMinRankedBattleSeconds()) {
                return "Ranked ELO ignored by anti-abuse (battle too short).";
            }
        }
        if (won) {
            CombatRankConfig.BotFallbackConfig botConfig = this.config.getBotFallbackConfig();
            int dailyCap = botConfig.getDailyCountedWins();
            if (dailyCap > 0) {
                String dayPrefix = this.getBotDailyWinDayPrefix();
                playerData.pruneBotDailyWins(dayPrefix);
                int countedWins = playerData.getBotDailyWins(this.getBotDailyWinKey(duoLadder));
                if (countedWins >= dailyCap) {
                    return "Ranked ELO ignored by bot daily win cap.";
                }
            }
        }
        return null;
    }

    private String getBotDailyWinDayPrefix() {
        return LocalDate.now(ZoneId.systemDefault()).toString() + "|";
    }

    private String getBotDailyWinKey(boolean duoLadder) {
        return this.getBotDailyWinDayPrefix() + (duoLadder ? "duo" : "solo");
    }

    private String getPairKey(UUID playerA, UUID playerB) {
        if (playerA.compareTo(playerB) <= 0) {
            return String.valueOf(playerA) + "|" + String.valueOf(playerB);
        }
        return String.valueOf(playerB) + "|" + String.valueOf(playerA);
    }

    private RewardGrantResult grantRankRewards(ServerPlayerEntity player, CombatRankPlayerData playerData, CombatRank oldRank, CombatRank newRank) {
        if (this.server == null || newRank.ordinal() <= oldRank.ordinal()) {
            return new RewardGrantResult(0L, 0, true);
        }
        long totalReward = 0L;
        int totalItems = 0;
        for (CombatRank rank : CombatRank.values()) {
            RewardGrantResult rewardGrant;
            if (rank.ordinal() <= oldRank.ordinal() || rank.ordinal() > newRank.ordinal() || playerData.hasClaimedReward(rank) || !(rewardGrant = this.grantRewardForRank(player, rank)).success()) continue;
            totalReward += rewardGrant.money();
            totalItems += rewardGrant.items();
            playerData.markRewardClaimed(rank);
        }
        return new RewardGrantResult(totalReward, totalItems, true);
    }

    private RewardGrantResult grantRewardForRank(ServerPlayerEntity player, CombatRank rank) {
        boolean moneySuccess;
        long moneyReward = this.config.getRewardForRank(rank);
        boolean bl = moneySuccess = moneyReward <= 0L || this.economyService.reward(this.server, player, moneyReward, this.config.getCobbleDollarsCommandTemplate());
        if (!moneySuccess) {
            return new RewardGrantResult(0L, 0, false);
        }
        List<CombatRankItemReward> itemRewards = this.config.getRewardItemsForRank(rank);
        if (!this.areItemRewardsValid(itemRewards)) {
            return new RewardGrantResult(moneyReward, 0, false);
        }
        int totalItemsGranted = 0;
        for (CombatRankItemReward itemReward : itemRewards) {
            int granted = this.giveItemReward(player, itemReward);
            totalItemsGranted += granted;
        }
        return new RewardGrantResult(moneyReward, totalItemsGranted, true);
    }

    private boolean isRewardDefinitionValid(CombatRank rank) {
        long moneyReward = this.config.getRewardForRank(rank);
        List<CombatRankItemReward> itemRewards = this.config.getRewardItemsForRank(rank);
        if (moneyReward <= 0L && itemRewards.isEmpty()) {
            return false;
        }
        return this.areItemRewardsValid(itemRewards);
    }

    private boolean areItemRewardsValid(List<CombatRankItemReward> itemRewards) {
        for (CombatRankItemReward itemReward : itemRewards) {
            if (itemReward == null || itemReward.count() <= 0 || itemReward.itemId() == null || itemReward.itemId().isBlank()) {
                return false;
            }
            Identifier itemId = Identifier.tryParse((String)itemReward.itemId());
            if (itemId == null) {
                CobblemonChallenge.LOGGER.warn("Invalid combat rank reward item id: {}", itemReward.itemId());
                return false;
            }
            Item item = Registries.ITEM.getOrEmpty(itemId).orElse(null);
            if (item != null && item != Items.AIR) continue;
            CobblemonChallenge.LOGGER.warn("Unknown combat rank reward item id: {}", itemReward.itemId());
            return false;
        }
        return true;
    }

    private int giveItemReward(ServerPlayerEntity player, CombatRankItemReward itemReward) {
        int chunk;
        if (itemReward == null || itemReward.count() <= 0 || itemReward.itemId() == null || itemReward.itemId().isBlank()) {
            return 0;
        }
        Identifier itemId = Identifier.tryParse((String)itemReward.itemId());
        if (itemId == null) {
            CobblemonChallenge.LOGGER.warn("Invalid combat rank reward item id: {}", itemReward.itemId());
            return 0;
        }
        Item item = Registries.ITEM.getOrEmpty(itemId).orElse(null);
        if (item == null || item == Items.AIR) {
            CobblemonChallenge.LOGGER.warn("Unknown combat rank reward item id: {}", itemReward.itemId());
            return 0;
        }
        int given = 0;
        for (int remaining = itemReward.count(); remaining > 0; remaining -= chunk) {
            chunk = Math.min(remaining, item.getMaxCount());
            ItemStack rewardStack = new ItemStack((ItemConvertible)item, chunk);
            int beforeCount = rewardStack.getCount();
            player.getInventory().insertStack(rewardStack);
            if (!rewardStack.isEmpty()) {
                player.dropItem(rewardStack, false);
            }
            given += beforeCount;
        }
        return given;
    }

    private void broadcastRankUp(ServerPlayerEntity player, CombatRank newRank) {
        if (this.server == null || this.config == null) {
            return;
        }
        String messageTemplate = this.config.getBroadcastMessage(newRank);
        if (messageTemplate == null || messageTemplate.isBlank()) {
            return;
        }
        String replaced = messageTemplate.replace("%player%", player.getGameProfile().getName());
        MutableText broadcastComponent = Text.literal((String)"[RANK UP] ").formatted(new Formatting[]{Formatting.GOLD, Formatting.BOLD});
        int rankPlaceholderIndex = replaced.indexOf("%rank%");
        if (rankPlaceholderIndex < 0) {
            broadcastComponent.append((Text)Text.literal((String)replaced).formatted(Formatting.WHITE));
        } else {
            String prefix = replaced.substring(0, rankPlaceholderIndex);
            String suffix = replaced.substring(rankPlaceholderIndex + "%rank%".length());
            if (!prefix.isEmpty()) {
                broadcastComponent.append((Text)Text.literal((String)prefix).formatted(Formatting.WHITE));
            }
            broadcastComponent.append(this.getDisplayRankComponent(newRank));
            if (!suffix.isEmpty()) {
                broadcastComponent.append((Text)Text.literal((String)suffix).formatted(Formatting.WHITE));
            }
        }
        this.server.getPlayerManager().broadcast((Text)broadcastComponent, false);
    }

    private void applyChatPrefix(ServerPlayerEntity player, CombatRank rank) {
        Team currentTeam;
        if (this.server == null || this.config == null) {
            return;
        }
        ServerScoreboard scoreboard = this.server.getScoreboard();
        String scoreHolderName = player.getNameForScoreboard();
        String teamName = "combatrank_" + rank.name().toLowerCase();
        Team team = scoreboard.getTeam(teamName);
        if (team == null) {
            team = scoreboard.addTeam(teamName);
        }
        if ((currentTeam = scoreboard.getScoreHolderTeam(scoreHolderName)) != null && currentTeam != team && currentTeam.getName().startsWith("combatrank_")) {
            try {
                scoreboard.clearTeam(scoreHolderName);
            }
            catch (IllegalStateException exception) {
                CobblemonChallenge.LOGGER.debug("Skipping stale combat rank team cleanup for {}", scoreHolderName, exception);
            }
        }
        team.setColor(this.config.getRankColor(rank));
        team.setPrefix(this.getBracketedRankComponent(rank));
        Team latestTeam = scoreboard.getScoreHolderTeam(scoreHolderName);
        if (latestTeam != team) {
            scoreboard.addScoreHolderToTeam(scoreHolderName, team);
        }
    }

    private Text buildGradientBoldText(String text, List<Integer> gradient) {
        List<Integer> palette;
        List<Integer> list = palette = gradient == null || gradient.isEmpty() ? List.of(Integer.valueOf(0xFFFFFF)) : gradient;
        if (text == null || text.isEmpty()) {
            return Text.empty();
        }
        MutableText output = Text.empty();
        int totalChars = text.length();
        for (int index = 0; index < totalChars; ++index) {
            int colorValue;
            char character = text.charAt(index);
            if (totalChars == 1 || palette.size() == 1) {
                colorValue = palette.get(0);
            } else {
                double progress = (double)index / (double)(totalChars - 1);
                colorValue = this.interpolateGradientColor(palette, progress);
            }
            TextColor textColor = TextColor.fromRgb((int)(colorValue & 0xFFFFFF));
            output.append((Text)Text.literal((String)String.valueOf(character)).styled(style -> style.withBold(Boolean.valueOf(true)).withColor(textColor)));
        }
        return output;
    }

    private int interpolateGradientColor(List<Integer> palette, double progress) {
        if (palette.size() == 1) {
            return palette.get(0);
        }
        double clamped = Math.max(0.0, Math.min(1.0, progress));
        double scaled = clamped * (double)(palette.size() - 1);
        int leftIndex = (int)Math.floor(scaled);
        int rightIndex = Math.min(palette.size() - 1, leftIndex + 1);
        double t = scaled - (double)leftIndex;
        int left = palette.get(leftIndex);
        int right = palette.get(rightIndex);
        int leftR = left >> 16 & 0xFF;
        int leftG = left >> 8 & 0xFF;
        int leftB = left & 0xFF;
        int rightR = right >> 16 & 0xFF;
        int rightG = right >> 8 & 0xFF;
        int rightB = right & 0xFF;
        int r = (int)Math.round((double)leftR + (double)(rightR - leftR) * t);
        int g = (int)Math.round((double)leftG + (double)(rightG - leftG) * t);
        int b = (int)Math.round((double)leftB + (double)(rightB - leftB) * t);
        return r << 16 | g << 8 | b;
    }

    private String shortUuid(UUID uuid) {
        String compactUuid = uuid.toString().replace("-", "");
        return compactUuid.substring(0, Math.min(8, compactUuid.length()));
    }

    private void normalizeLoadedRanks() {
        if (this.config == null) {
            return;
        }
        for (Map.Entry<UUID, CombatRankPlayerData> entry : this.storage.entries().entrySet()) {
            CombatRankPlayerData playerData = entry.getValue();
            playerData.normalizeClaimedRewards();
            playerData.initializeModes(this.config.getDefaultElo(), this.config.resolveRank(this.config.getDefaultElo()));
            CombatRank soloRank = this.config.resolveRank(playerData.getModeElo(false));
            CombatRank duoRank = this.config.resolveRank(playerData.getModeElo(true));
            playerData.setModeCurrentRank(false, soloRank);
            playerData.setModeCurrentRank(true, duoRank);
            if (playerData.getModeHighestRank(false).ordinal() < soloRank.ordinal()) {
                playerData.setModeHighestRank(false, soloRank);
            }
            if (playerData.getModeHighestRank(true).ordinal() >= duoRank.ordinal()) continue;
            playerData.setModeHighestRank(true, duoRank);
        }
    }

    private record RewardGrantResult(long money, int items, boolean success) {
    }

    public record LeaderboardEntry(UUID playerId, String playerName, int elo, CombatRank rank, int wins, int losses) {
    }

    public record ClaimRewardsResult(long totalReward, int totalItems, int claimedRanks) {
    }

    public static enum RewardStatus {
        CLAIMED,
        CLAIMABLE,
        LOCKED,
        UNAVAILABLE;

    }
}
