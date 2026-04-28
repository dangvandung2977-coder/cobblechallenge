/*
 * Decompiled with CFR 0.152.
 */
package com.turtlehoarder.cobblemonchallenge.common.gui;

import com.turtlehoarder.cobblemonchallenge.common.CobblemonChallenge;
import com.turtlehoarder.cobblemonchallenge.common.battle.ChallengeBattleBuilder;
import com.turtlehoarder.cobblemonchallenge.common.battle.ChallengeBuilderException;
import com.turtlehoarder.cobblemonchallenge.common.command.ChallengeCommand;
import com.turtlehoarder.cobblemonchallenge.common.gui.LeadPokemonMenuProvider;
import com.turtlehoarder.cobblemonchallenge.common.matchmaking.ArenaMatchManager;
import com.turtlehoarder.cobblemonchallenge.common.util.ChallengeUtil;
import java.util.OptionalInt;
import java.util.UUID;
import java.util.Vector;
import net.minecraft.screen.NamedScreenHandlerFactory;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

public class LeadPokemonSelectionSession implements LeadPokemonSelectionController {
    private final LeadPokemonMenuProvider challengerMenuProvider;
    private final LeadPokemonMenuProvider challengedMenuProvider;
    private final ChallengeCommand.ChallengeRequest originRequest;
    private final UUID uuid;
    public long creationTime;
    private boolean timedOut = false;
    private boolean closedOut = false;
    private boolean battleCountdownStarted = false;
    private int battleCountdownSeconds = 5;
    private boolean challengerMenuPendingOpen = false;
    private boolean challengedMenuPendingOpen = false;
    private int challengerOpenAttempts = 0;
    private int challengedOpenAttempts = 0;
    private static final int BATTLE_START_DELAY_SECONDS = 5;
    public static Vector<LeadPokemonSelectionSession> SESSIONS_TO_CANCEL = new Vector();
    public static int LEAD_TIMEOUT_MILLIS = 120000;

    public LeadPokemonSelectionSession(UUID uuid, long creationTime, ChallengeCommand.ChallengeRequest request) {
        this.originRequest = request;
        this.uuid = uuid;
        this.creationTime = creationTime;
        ServerPlayerEntity challenger = LeadPokemonSelectionSession.resolveCurrentPlayer(request.challengerPlayer());
        ServerPlayerEntity challenged = LeadPokemonSelectionSession.resolveCurrentPlayer(request.challengedPlayer());
        this.challengerMenuProvider = new LeadPokemonMenuProvider(this, challenger, challenged, request);
        this.challengedMenuProvider = new LeadPokemonMenuProvider(this, challenged, challenger, request);
    }

    public void openPlayerMenus() {
        this.challengerMenuPendingOpen = !this.openMenuOrAutoReady(LeadPokemonSelectionSession.resolveCurrentPlayer(this.originRequest.challengerPlayer()), this.challengerMenuProvider, true);
        this.challengedMenuPendingOpen = !this.openMenuOrAutoReady(LeadPokemonSelectionSession.resolveCurrentPlayer(this.originRequest.challengedPlayer()), this.challengedMenuProvider, false);
        this.challengerMenuProvider.updateRivalCount(this.challengedMenuProvider.selectedSlots.size());
        this.challengedMenuProvider.updateRivalCount(this.challengerMenuProvider.selectedSlots.size());
        this.challengerMenuProvider.updateRivalReady(this.challengedMenuProvider.isReadyLockedIn());
        this.challengedMenuProvider.updateRivalReady(this.challengerMenuProvider.isReadyLockedIn());
        this.challengerMenuProvider.forceRefreshMenu();
        this.challengedMenuProvider.forceRefreshMenu();
        this.updateBattleCountdownState();
    }

    private ServerPlayerEntity getOtherPlayer(ServerPlayerEntity player) {
        if (player != null && player.getUuid().equals(this.originRequest.challengerPlayer().getUuid())) {
            return LeadPokemonSelectionSession.resolveCurrentPlayer(this.originRequest.challengedPlayer());
        }
        return LeadPokemonSelectionSession.resolveCurrentPlayer(this.originRequest.challengerPlayer());
    }

    public void onPokemonSelected(LeadPokemonMenuProvider menuProvider) {
        this.getOtherMenu(menuProvider).updateRivalCount(menuProvider.selectedSlots.size());
        this.getOtherMenu(menuProvider).updateRivalReady(menuProvider.isReadyLockedIn());
        this.updateBattleCountdownState();
    }

    public void onPokemonUnselected(LeadPokemonMenuProvider menuProvider) {
        this.getOtherMenu(menuProvider).updateRivalCount(menuProvider.selectedSlots.size());
        this.getOtherMenu(menuProvider).updateRivalReady(menuProvider.isReadyLockedIn());
        this.updateBattleCountdownState();
    }

    public void onReadyStateChanged(LeadPokemonMenuProvider menuProvider) {
        this.getOtherMenu(menuProvider).updateRivalReady(menuProvider.isReadyLockedIn());
        this.updateBattleCountdownState();
    }

    private void beginBattle() {
        SESSIONS_TO_CANCEL.add(this);
        this.challengerMenuProvider.forceCloseMenu();
        this.challengedMenuProvider.forceCloseMenu();
        ChallengeBattleBuilder challengeBuilder = new ChallengeBattleBuilder();
        ServerPlayerEntity challenger = LeadPokemonSelectionSession.resolveCurrentPlayer(this.originRequest.challengerPlayer());
        ServerPlayerEntity challenged = LeadPokemonSelectionSession.resolveCurrentPlayer(this.originRequest.challengedPlayer());
        if (challenger == null || challenged == null) {
            ArenaMatchManager.INSTANCE.cancelSelectionAndReturn(this.originRequest, "Challenge initialization failed (player unavailable).");
            return;
        }
        try {
            challengeBuilder.lvlxpvp(challenger, challenged, this.originRequest.level(), this.challengerMenuProvider.selectedSlots, this.challengedMenuProvider.selectedSlots, this.originRequest.format(), this.originRequest);
        }
        catch (ChallengeBuilderException e) {
            challenged.sendMessage((Text)Text.literal((String)(String.valueOf(Formatting.RED) + "There was an error initializing the challenge")), false);
            challenger.sendMessage((Text)Text.literal((String)(String.valueOf(Formatting.RED) + "There was an error initializing the challenge")), false);
            ArenaMatchManager.INSTANCE.cancelSelectionAndReturn(this.originRequest, "Challenge initialization failed.");
        }
    }

    public boolean teamPreviewOn() {
        return this.originRequest.preview();
    }

    private boolean isBattleReady() {
        return this.challengedMenuProvider.selectedSlots.size() == this.getMaxPokemonSelection() && this.challengerMenuProvider.selectedSlots.size() == this.getMaxPokemonSelection() && this.challengedMenuProvider.isReadyLockedIn() && this.challengerMenuProvider.isReadyLockedIn();
    }

    public int getMaxPokemonSelection() {
        return this.originRequest.format().getTotalPokemonSelected();
    }

    public long getCreationTimeMillis() {
        return this.creationTime;
    }

    private LeadPokemonMenuProvider getOtherMenu(LeadPokemonMenuProvider menu) {
        if (menu == this.challengedMenuProvider) {
            return this.challengerMenuProvider;
        }
        return this.challengedMenuProvider;
    }

    public void timeoutRequest() {
        if (this.timedOut || this.closedOut) {
            return;
        }
        this.timedOut = true;
        this.challengerMenuProvider.autoReadyWithRandom();
        this.challengedMenuProvider.autoReadyWithRandom();
        this.challengedMenuProvider.updateRivalCount(this.challengerMenuProvider.selectedSlots.size());
        this.challengerMenuProvider.updateRivalCount(this.challengedMenuProvider.selectedSlots.size());
        this.challengedMenuProvider.updateRivalReady(this.challengerMenuProvider.isReadyLockedIn());
        this.challengerMenuProvider.updateRivalReady(this.challengedMenuProvider.isReadyLockedIn());
        this.challengedMenuProvider.forceRefreshMenu();
        this.challengerMenuProvider.forceRefreshMenu();
        if (ChallengeUtil.isPlayerOnline(this.originRequest.challengerPlayer())) {
            this.originRequest.challengerPlayer().sendMessage((Text)Text.literal((String)(String.valueOf(Formatting.GOLD) + "Selection time ended. Missing picks were filled randomly.")));
        }
        if (ChallengeUtil.isPlayerOnline(this.originRequest.challengedPlayer())) {
            this.originRequest.challengedPlayer().sendMessage((Text)Text.literal((String)(String.valueOf(Formatting.GOLD) + "Selection time ended. Missing picks were filled randomly.")));
        }
        this.updateBattleCountdownState();
    }

    public void onPlayerCloseMenu(ServerPlayerEntity player) {
        if (!(this.timedOut || this.isBattleReady() || this.closedOut)) {
            this.closedOut = true;
            ServerPlayerEntity otherPlayer = this.getOtherPlayer(player);
            if (player != null) {
                player.sendMessage((Text)Text.literal((String)(String.valueOf(Formatting.RED) + String.format("You have cancelled the challenge to %s", otherPlayer == null ? "opponent" : otherPlayer.getDisplayName().getString()))));
            }
            if (otherPlayer != null) {
                otherPlayer.sendMessage((Text)Text.literal((String)(String.valueOf(Formatting.RED) + String.format("%s has cancelled the request", player.getDisplayName().getString()))));
            }
            this.challengerMenuProvider.forceCloseMenu();
            this.challengedMenuProvider.forceCloseMenu();
            ArenaMatchManager.INSTANCE.cancelSelectionAndReturn(this.originRequest, "Challenge cancelled before battle start.");
            SESSIONS_TO_CANCEL.add(this);
        }
    }

    public UUID getUuid() {
        return this.uuid;
    }

    public void doTick() {
        this.retryPendingMenuOpens();
        this.challengedMenuProvider.timedGuiUpdate();
        this.challengerMenuProvider.timedGuiUpdate();
        if (!this.battleCountdownStarted) {
            return;
        }
        if (!this.isBattleReady()) {
            this.battleCountdownStarted = false;
            this.battleCountdownSeconds = 5;
            return;
        }
        if (this.battleCountdownSeconds <= 0) {
            CobblemonChallenge.LOGGER.info("Selection countdown complete, initiating battle sequence");
            this.beginBattle();
            return;
        }
        String countdownMessage = String.valueOf(Formatting.AQUA) + "All Pokemon selected. Battle starts in " + String.valueOf(Formatting.GOLD) + this.battleCountdownSeconds + String.valueOf(Formatting.AQUA) + " second(s)...";
        ServerPlayerEntity challenger = LeadPokemonSelectionSession.resolveCurrentPlayer(this.originRequest.challengerPlayer());
        ServerPlayerEntity challenged = LeadPokemonSelectionSession.resolveCurrentPlayer(this.originRequest.challengedPlayer());
        if (challenger != null) {
            challenger.sendMessage((Text)Text.literal((String)countdownMessage), true);
        }
        if (challenged != null) {
            challenged.sendMessage((Text)Text.literal((String)countdownMessage), true);
        }
        --this.battleCountdownSeconds;
    }

    public boolean hasTimedOut() {
        return this.timedOut;
    }

    private void updateBattleCountdownState() {
        if (!this.isBattleReady()) {
            this.battleCountdownStarted = false;
            this.battleCountdownSeconds = 5;
            return;
        }
        if (!this.battleCountdownStarted) {
            this.battleCountdownStarted = true;
            this.battleCountdownSeconds = 5;
        }
    }

    private boolean openMenuOrAutoReady(ServerPlayerEntity player, LeadPokemonMenuProvider provider, boolean challengerSide) {
        ServerPlayerEntity listedPlayer;
        if (player == null || provider == null) {
            return false;
        }
        ServerPlayerEntity serverPlayerEntity = listedPlayer = player.getServer() == null ? null : player.getServer().getPlayerManager().getPlayer(player.getUuid());
        if (listedPlayer == null) {
            int attempts;
            int n = attempts = challengerSide ? (this.challengerOpenAttempts = this.challengerOpenAttempts + 1) : (this.challengedOpenAttempts = this.challengedOpenAttempts + 1);
            if (attempts == 1 || attempts % 5 == 0) {
                player.sendMessage((Text)Text.literal((String)(String.valueOf(Formatting.YELLOW) + "Waiting for player sync before opening lead menu...")), false);
            }
            return false;
        }
        OptionalInt openedMenuId = listedPlayer.openHandledScreen((NamedScreenHandlerFactory)provider);
        if (openedMenuId.isEmpty()) {
            int attempts;
            int n = attempts = challengerSide ? (this.challengerOpenAttempts = this.challengerOpenAttempts + 1) : (this.challengedOpenAttempts = this.challengedOpenAttempts + 1);
            if (attempts == 1 || attempts % 5 == 0) {
                listedPlayer.sendMessage((Text)Text.literal((String)(String.valueOf(Formatting.YELLOW) + "Could not open lead menu yet. Retrying...")), false);
            }
            return false;
        }
        listedPlayer.sendMessage((Text)Text.literal((String)(String.valueOf(Formatting.AQUA) + "Lead selection menu opened.")), true);
        return true;
    }

    private void retryPendingMenuOpens() {
        if (this.timedOut || this.closedOut) {
            return;
        }
        this.challengerMenuPendingOpen = this.challengerMenuPendingOpen && !this.challengerMenuProvider.hasOpenedMenu() ? !this.openMenuOrAutoReady(LeadPokemonSelectionSession.resolveCurrentPlayer(this.originRequest.challengerPlayer()), this.challengerMenuProvider, true) : false;
        this.challengedMenuPendingOpen = this.challengedMenuPendingOpen && !this.challengedMenuProvider.hasOpenedMenu() ? !this.openMenuOrAutoReady(LeadPokemonSelectionSession.resolveCurrentPlayer(this.originRequest.challengedPlayer()), this.challengedMenuProvider, false) : false;
    }

    private static ServerPlayerEntity resolveCurrentPlayer(ServerPlayerEntity fallback) {
        ServerPlayerEntity online;
        if (fallback == null) {
            return null;
        }
        if (fallback.getServer() != null && (online = fallback.getServer().getPlayerManager().getPlayer(fallback.getUuid())) != null) {
            return online;
        }
        return fallback;
    }
}
