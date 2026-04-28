package com.turtlehoarder.cobblemonchallenge.common.gui;

import com.turtlehoarder.cobblemonchallenge.common.matchmaking.ArenaMatchManager;
import com.turtlehoarder.cobblemonchallenge.common.matchmaking.RankedBotMatchManager;
import java.util.OptionalInt;
import java.util.UUID;
import net.minecraft.screen.NamedScreenHandlerFactory;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

public class BotLeadPokemonSelectionSession implements LeadPokemonSelectionController {
    private static final int BATTLE_START_DELAY_SECONDS = 5;
    private final UUID uuid;
    private final long creationTime;
    private final RankedBotMatchManager.BotChallengeRequest request;
    private final LeadPokemonMenuProvider playerMenuProvider;
    private boolean timedOut = false;
    private boolean closedOut = false;
    private boolean battleCountdownStarted = false;
    private int battleCountdownSeconds = 5;
    private boolean menuPendingOpen = false;
    private int openAttempts = 0;

    public BotLeadPokemonSelectionSession(UUID uuid, long creationTime, RankedBotMatchManager.BotChallengeRequest request) {
        this.uuid = uuid;
        this.creationTime = creationTime;
        this.request = request;
        this.playerMenuProvider = new LeadPokemonMenuProvider(this, request.player(), request.botName(), request.botParty(), request.menuRequest());
        this.playerMenuProvider.updateRivalCount(this.getMaxPokemonSelection());
        this.playerMenuProvider.updateRivalReady(true);
    }

    public UUID getUuid() {
        return this.uuid;
    }

    public void openPlayerMenu() {
        this.menuPendingOpen = !this.openMenuOrAutoReady();
        this.playerMenuProvider.updateRivalCount(this.getMaxPokemonSelection());
        this.playerMenuProvider.updateRivalReady(true);
        this.playerMenuProvider.forceRefreshMenu();
        this.updateBattleCountdownState();
    }

    public void doTick() {
        this.retryPendingMenuOpen();
        this.playerMenuProvider.timedGuiUpdate();
        if (!this.hasTimedOut() && this.creationTime + (long)LeadPokemonSelectionSession.LEAD_TIMEOUT_MILLIS < System.currentTimeMillis()) {
            this.timeoutRequest();
        }
        if (!this.battleCountdownStarted) {
            return;
        }
        if (!this.isBattleReady()) {
            this.battleCountdownStarted = false;
            this.battleCountdownSeconds = BATTLE_START_DELAY_SECONDS;
            return;
        }
        if (this.battleCountdownSeconds <= 0) {
            this.beginBattle();
            return;
        }
        this.request.player().sendMessage((Text)Text.literal((String)(String.valueOf(Formatting.AQUA) + "All Pokemon selected. Bot battle starts in " + String.valueOf(Formatting.GOLD) + this.battleCountdownSeconds + String.valueOf(Formatting.AQUA) + " second(s)...")), true);
        --this.battleCountdownSeconds;
    }

    public boolean isClosedOut() {
        return this.closedOut;
    }

    public boolean hasTimedOut() {
        return this.timedOut;
    }

    public boolean isDone() {
        return this.closedOut;
    }

    public void timeoutRequest() {
        if (this.timedOut || this.closedOut) {
            return;
        }
        this.timedOut = true;
        this.playerMenuProvider.autoReadyWithRandom();
        this.playerMenuProvider.updateRivalCount(this.getMaxPokemonSelection());
        this.playerMenuProvider.updateRivalReady(true);
        this.playerMenuProvider.forceRefreshMenu();
        this.request.player().sendMessage((Text)Text.literal((String)(String.valueOf(Formatting.GOLD) + "Selection time ended. Missing picks were filled randomly.")), false);
        this.updateBattleCountdownState();
    }

    private void beginBattle() {
        if (this.closedOut) {
            return;
        }
        this.closedOut = true;
        this.playerMenuProvider.forceCloseMenu();
        RankedBotMatchManager.INSTANCE.beginBattle(this.request, this.playerMenuProvider.selectedSlots);
    }

    private boolean isBattleReady() {
        return this.playerMenuProvider.selectedSlots.size() == this.getMaxPokemonSelection() && this.playerMenuProvider.isReadyLockedIn();
    }

    private void updateBattleCountdownState() {
        if (!this.isBattleReady()) {
            this.battleCountdownStarted = false;
            this.battleCountdownSeconds = BATTLE_START_DELAY_SECONDS;
            return;
        }
        if (!this.battleCountdownStarted) {
            this.battleCountdownStarted = true;
            this.battleCountdownSeconds = BATTLE_START_DELAY_SECONDS;
        }
    }

    private boolean openMenuOrAutoReady() {
        ServerPlayerEntity player = this.request.player();
        if (player == null || player.getServer() == null || player.getServer().getPlayerManager().getPlayer(player.getUuid()) == null) {
            ++this.openAttempts;
            return false;
        }
        OptionalInt openedMenuId = player.openHandledScreen((NamedScreenHandlerFactory)this.playerMenuProvider);
        if (openedMenuId.isEmpty()) {
            ++this.openAttempts;
            if (this.openAttempts == 1 || this.openAttempts % 5 == 0) {
                player.sendMessage((Text)Text.literal((String)(String.valueOf(Formatting.YELLOW) + "Could not open lead menu yet. Retrying...")), false);
            }
            return false;
        }
        player.sendMessage((Text)Text.literal((String)(String.valueOf(Formatting.AQUA) + "Lead selection menu opened for bot battle.")), true);
        return true;
    }

    private void retryPendingMenuOpen() {
        if (this.timedOut || this.closedOut || !this.menuPendingOpen || this.playerMenuProvider.hasOpenedMenu()) {
            return;
        }
        this.menuPendingOpen = !this.openMenuOrAutoReady();
    }

    @Override
    public boolean teamPreviewOn() {
        return this.request.preview();
    }

    @Override
    public int getMaxPokemonSelection() {
        return this.request.format().getTotalPokemonSelected();
    }

    @Override
    public long getCreationTimeMillis() {
        return this.creationTime;
    }

    @Override
    public void onPokemonSelected(LeadPokemonMenuProvider menuProvider) {
        menuProvider.updateRivalCount(this.getMaxPokemonSelection());
        menuProvider.updateRivalReady(true);
        this.updateBattleCountdownState();
    }

    @Override
    public void onPokemonUnselected(LeadPokemonMenuProvider menuProvider) {
        menuProvider.updateRivalCount(this.getMaxPokemonSelection());
        menuProvider.updateRivalReady(true);
        this.updateBattleCountdownState();
    }

    @Override
    public void onReadyStateChanged(LeadPokemonMenuProvider menuProvider) {
        menuProvider.updateRivalReady(true);
        this.updateBattleCountdownState();
    }

    @Override
    public void onPlayerCloseMenu(ServerPlayerEntity player) {
        if (this.timedOut || this.isBattleReady() || this.closedOut) {
            return;
        }
        this.closedOut = true;
        if (player != null) {
            player.sendMessage((Text)Text.literal((String)(String.valueOf(Formatting.RED) + "You have cancelled the bot battle.")), false);
        }
        this.playerMenuProvider.forceCloseMenu();
        ArenaMatchManager.INSTANCE.cancelBotSelectionAndReturn(this.request, "Bot battle cancelled before start.");
    }
}
