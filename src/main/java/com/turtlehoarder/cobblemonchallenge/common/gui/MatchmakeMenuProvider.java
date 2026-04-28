/*
 * Decompiled with CFR 0.152.
 */
package com.turtlehoarder.cobblemonchallenge.common.gui;

import com.turtlehoarder.cobblemonchallenge.common.battle.ChallengeFormat;
import com.turtlehoarder.cobblemonchallenge.common.gui.MatchmakeMenu;
import com.turtlehoarder.cobblemonchallenge.common.matchmaking.MatchmakingManager;
import com.turtlehoarder.cobblemonchallenge.common.rank.BattleQueueType;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemConvertible;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.NamedScreenHandlerFactory;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class MatchmakeMenuProvider
implements NamedScreenHandlerFactory {
    private static final int FIXED_MATCH_LEVEL = 50;
    private static final boolean FIXED_MATCH_PREVIEW = false;
    private static final int INFO_SLOT = 4;
    private static final int RANK_SLOT = 12;
    private static final int UNRANK_SLOT = 14;
    private static final int PREVIEW_TOGGLE_SLOT = 20;
    private static final int LEVEL_TOGGLE_SLOT = 24;
    private static final int SOLO_SLOT = 12;
    private static final int DUOS_SLOT = 14;
    private static final int[] FORMAT_SLOTS = new int[]{10, 11, 12, 13, 14, 15};
    private static final int BACK_SLOT = 30;
    private static final int LEAVE_SLOT = 32;
    private static final int QUEUE_INFO_SLOT = 13;
    private static final int QUEUE_CANCEL_SLOT = 22;
    private final ServerPlayerEntity player;
    private final int battleLevel;
    private final boolean previewEnabled;
    private final MenuStage stage;
    private final ModeCategory selectedCategory;
    private final Map<Integer, ChallengeFormat> formatSlotMap = new LinkedHashMap<Integer, ChallengeFormat>();

    public MatchmakeMenuProvider(ServerPlayerEntity player, int battleLevel, boolean previewEnabled) {
        this(player, battleLevel, previewEnabled, MenuStage.SETTINGS, null);
    }

    public static MatchmakeMenuProvider queuedStatus(ServerPlayerEntity player) {
        MatchmakingManager.QueueState queueState = MatchmakingManager.INSTANCE.getQueueState(player.getUuid());
        int level = FIXED_MATCH_LEVEL;
        boolean preview = FIXED_MATCH_PREVIEW;
        if (queueState.queued() && queueState.queue() != null) {
            level = queueState.queue().level();
            preview = queueState.queue().preview();
        }
        return new MatchmakeMenuProvider(player, level, preview, MenuStage.QUEUE_STATUS, null);
    }

    private MatchmakeMenuProvider(ServerPlayerEntity player, int battleLevel, boolean previewEnabled, MenuStage stage, ModeCategory selectedCategory) {
        this.player = player;
        this.battleLevel = this.normalizeBattleLevel(battleLevel);
        this.previewEnabled = FIXED_MATCH_PREVIEW;
        this.stage = stage;
        this.selectedCategory = selectedCategory;
    }

    @NotNull
    public Text getDisplayName() {
        return switch (this.stage.ordinal()) {
            default -> throw new MatchException(null, null);
            case 0 -> Text.literal((String)"Matchmaking Setup");
            case 1 -> Text.literal((String)"Ranked: Select Mode");
            case 2 -> Text.literal((String)"Unranked: Select Type");
            case 3 -> Text.literal((String)"Unranked: Select Format");
            case 4 -> Text.literal((String)"Matchmaking: Queue Status");
        };
    }

    @Nullable
    public ScreenHandler createMenu(int containerId, PlayerInventory inventory, PlayerEntity pPlayer) {
        MatchmakeMenu menu = new MatchmakeMenu(this, containerId, inventory);
        this.fillBackground(menu);
        switch (this.stage.ordinal()) {
            case 0: {
                this.fillSettingsMenu(menu);
                break;
            }
            case 1: {
                this.fillRankedModeMenu(menu);
                break;
            }
            case 2: {
                this.fillUnrankedTypeMenu(menu);
                break;
            }
            case 3: {
                this.fillUnrankedFormatMenu(menu);
                break;
            }
            case 4: {
                this.fillQueueStatusMenu(menu);
            }
        }
        this.fillCommonControls(menu);
        return menu;
    }

    private void fillBackground(MatchmakeMenu menu) {
        for (int slot = 0; slot < 36; ++slot) {
            ItemStack filler = slot < 9 ? new ItemStack((ItemConvertible)Items.LIGHT_BLUE_STAINED_GLASS_PANE) : (slot >= 27 ? new ItemStack((ItemConvertible)Items.BLUE_STAINED_GLASS_PANE) : new ItemStack((ItemConvertible)Items.GRAY_STAINED_GLASS_PANE));
            filler.set(DataComponentTypes.CUSTOM_NAME, Text.literal((String)" "));
            menu.setStackInSlot(slot, menu.getRevision(), filler);
        }
    }

    private void fillSettingsMenu(MatchmakeMenu menu) {
        ItemStack info = new ItemStack((ItemConvertible)Items.COMPASS);
        ArrayList<Text> lore = new ArrayList<Text>();
        lore.add((Text)Text.literal((String)(String.valueOf(Formatting.YELLOW) + "Preview Mode: " + String.valueOf(Formatting.WHITE) + "NoPreview")));
        lore.add((Text)Text.literal((String)(String.valueOf(Formatting.YELLOW) + "Battle Level: " + String.valueOf(Formatting.WHITE) + FIXED_MATCH_LEVEL)));
        lore.add((Text)Text.literal((String)(String.valueOf(Formatting.GRAY) + "Ranked and Unranked are locked to fixed settings.")));
        lore.add((Text)Text.literal((String)(String.valueOf(Formatting.GRAY) + "Choose Ranked or Unranked to join queue.")));
        this.appendQueueStatusLore(lore);
        info.set(DataComponentTypes.CUSTOM_NAME, Text.literal((String)(String.valueOf(Formatting.GOLD) + String.valueOf(Formatting.BOLD) + "Matchmaking Info")));
        info.set(DataComponentTypes.LORE, new LoreComponent(lore));
        menu.setStackInSlot(INFO_SLOT, menu.getRevision(), info);
        ItemStack rank = new ItemStack((ItemConvertible)Items.NETHERITE_SWORD);
        rank.set(DataComponentTypes.CUSTOM_NAME, Text.literal((String)(String.valueOf(Formatting.LIGHT_PURPLE) + String.valueOf(Formatting.BOLD) + "Ranked")));
        rank.set(DataComponentTypes.LORE, new LoreComponent(List.of(Text.literal((String)(String.valueOf(Formatting.WHITE) + "Open Ranked mode menu")), Text.literal((String)(String.valueOf(Formatting.GRAY) + "Only Solo 6v6 and Duo 4v4")))));
        menu.setStackInSlot(RANK_SLOT, menu.getRevision(), rank);
        ItemStack unrank = new ItemStack((ItemConvertible)Items.IRON_SWORD);
        unrank.set(DataComponentTypes.CUSTOM_NAME, Text.literal((String)(String.valueOf(Formatting.GREEN) + String.valueOf(Formatting.BOLD) + "Unranked")));
        unrank.set(DataComponentTypes.LORE, new LoreComponent(List.of(Text.literal((String)(String.valueOf(Formatting.WHITE) + "Open Unranked mode menu")), Text.literal((String)(String.valueOf(Formatting.GRAY) + "All original solo/duo formats")))));
        menu.setStackInSlot(UNRANK_SLOT, menu.getRevision(), unrank);
        ItemStack previewLock = new ItemStack((ItemConvertible)Items.BARRIER);
        previewLock.set(DataComponentTypes.CUSTOM_NAME, Text.literal((String)(String.valueOf(Formatting.RED) + "Preview Locked: " + String.valueOf(Formatting.WHITE) + "NoPreview")));
        previewLock.set(DataComponentTypes.LORE, new LoreComponent(List.of(Text.literal((String)(String.valueOf(Formatting.GRAY) + "This matchmaking setting cannot be changed.")))));
        menu.setStackInSlot(PREVIEW_TOGGLE_SLOT, menu.getRevision(), previewLock);
        ItemStack levelLock = new ItemStack((ItemConvertible)Items.BARRIER);
        levelLock.set(DataComponentTypes.CUSTOM_NAME, Text.literal((String)(String.valueOf(Formatting.RED) + "Level Locked: " + String.valueOf(Formatting.WHITE) + FIXED_MATCH_LEVEL)));
        levelLock.set(DataComponentTypes.LORE, new LoreComponent(List.of(Text.literal((String)(String.valueOf(Formatting.GRAY) + "This matchmaking setting cannot be changed.")))));
        menu.setStackInSlot(LEVEL_TOGGLE_SLOT, menu.getRevision(), levelLock);
    }

    private void fillRankedModeMenu(MatchmakeMenu menu) {
        this.formatSlotMap.clear();
        ItemStack info = new ItemStack((ItemConvertible)Items.BOOK);
        ArrayList<Text> lore = new ArrayList<Text>();
        lore.add((Text)Text.literal((String)(String.valueOf(Formatting.YELLOW) + "Queue Type: " + String.valueOf(Formatting.WHITE) + "Ranked")));
        lore.add((Text)Text.literal((String)(String.valueOf(Formatting.YELLOW) + "Preview: " + String.valueOf(Formatting.WHITE) + (this.previewEnabled ? "Preview" : "NoPreview"))));
        lore.add((Text)Text.literal((String)(String.valueOf(Formatting.YELLOW) + "Level: " + String.valueOf(Formatting.WHITE) + this.battleLevel)));
        lore.add((Text)Text.literal((String)(String.valueOf(Formatting.GRAY) + "Available: Solo 6v6 and Duo 4v4")));
        this.appendQueueStatusLore(lore);
        info.set(DataComponentTypes.CUSTOM_NAME, Text.literal((String)(String.valueOf(Formatting.GOLD) + "Ranked Setup")));
        info.set(DataComponentTypes.LORE, new LoreComponent(lore));
        menu.setStackInSlot(4, menu.getRevision(), info);
        ItemStack solo = new ItemStack((ItemConvertible)Items.GOLDEN_SWORD);
        solo.set(DataComponentTypes.CUSTOM_NAME, Text.literal((String)(String.valueOf(Formatting.AQUA) + String.valueOf(Formatting.BOLD) + "Solo Rank 6v6")));
        solo.set(DataComponentTypes.LORE, new LoreComponent(List.of(Text.literal((String)(String.valueOf(Formatting.WHITE) + "Click to queue ranked Solo 6v6")))));
        menu.setStackInSlot(12, menu.getRevision(), solo);
        ItemStack duo = new ItemStack((ItemConvertible)Items.DIAMOND_SWORD);
        duo.set(DataComponentTypes.CUSTOM_NAME, Text.literal((String)(String.valueOf(Formatting.LIGHT_PURPLE) + String.valueOf(Formatting.BOLD) + "Duo Rank 4v4")));
        duo.set(DataComponentTypes.LORE, new LoreComponent(List.of(Text.literal((String)(String.valueOf(Formatting.WHITE) + "Click to queue ranked Double 4v4")))));
        menu.setStackInSlot(14, menu.getRevision(), duo);
    }

    private void fillUnrankedTypeMenu(MatchmakeMenu menu) {
        this.formatSlotMap.clear();
        ItemStack info = new ItemStack((ItemConvertible)Items.BOOK);
        ArrayList<Text> lore = new ArrayList<Text>();
        lore.add((Text)Text.literal((String)(String.valueOf(Formatting.YELLOW) + "Queue Type: " + String.valueOf(Formatting.WHITE) + "Unranked")));
        lore.add((Text)Text.literal((String)(String.valueOf(Formatting.YELLOW) + "Preview: " + String.valueOf(Formatting.WHITE) + (this.previewEnabled ? "Preview" : "NoPreview"))));
        lore.add((Text)Text.literal((String)(String.valueOf(Formatting.YELLOW) + "Level: " + String.valueOf(Formatting.WHITE) + this.battleLevel)));
        lore.add((Text)Text.literal((String)(String.valueOf(Formatting.GRAY) + "Choose Solo or Duos")));
        this.appendQueueStatusLore(lore);
        info.set(DataComponentTypes.CUSTOM_NAME, Text.literal((String)(String.valueOf(Formatting.GOLD) + "Unranked Setup")));
        info.set(DataComponentTypes.LORE, new LoreComponent(lore));
        menu.setStackInSlot(4, menu.getRevision(), info);
        ItemStack solo = new ItemStack((ItemConvertible)Items.IRON_SWORD);
        solo.set(DataComponentTypes.CUSTOM_NAME, Text.literal((String)(String.valueOf(Formatting.AQUA) + String.valueOf(Formatting.BOLD) + "Solo")));
        solo.set(DataComponentTypes.LORE, new LoreComponent(List.of(Text.literal((String)(String.valueOf(Formatting.WHITE) + "Open original solo formats")))));
        menu.setStackInSlot(12, menu.getRevision(), solo);
        ItemStack duo = new ItemStack((ItemConvertible)Items.DIAMOND_SWORD);
        duo.set(DataComponentTypes.CUSTOM_NAME, Text.literal((String)(String.valueOf(Formatting.LIGHT_PURPLE) + String.valueOf(Formatting.BOLD) + "Duos")));
        duo.set(DataComponentTypes.LORE, new LoreComponent(List.of(Text.literal((String)(String.valueOf(Formatting.WHITE) + "Open original duo formats")))));
        menu.setStackInSlot(14, menu.getRevision(), duo);
    }

    private void fillUnrankedFormatMenu(MatchmakeMenu menu) {
        this.formatSlotMap.clear();
        ItemStack info = new ItemStack((ItemConvertible)Items.BOOK);
        ArrayList<Text> lore = new ArrayList<Text>();
        lore.add((Text)Text.literal((String)(String.valueOf(Formatting.YELLOW) + "Queue Type: " + String.valueOf(Formatting.WHITE) + "Unranked")));
        lore.add((Text)Text.literal((String)(String.valueOf(Formatting.YELLOW) + "Mode: " + String.valueOf(Formatting.WHITE) + (this.selectedCategory == ModeCategory.DUOS ? "Duos" : "Solo"))));
        lore.add((Text)Text.literal((String)(String.valueOf(Formatting.YELLOW) + "Preview: " + String.valueOf(Formatting.WHITE) + (this.previewEnabled ? "Preview" : "NoPreview"))));
        lore.add((Text)Text.literal((String)(String.valueOf(Formatting.YELLOW) + "Level: " + String.valueOf(Formatting.WHITE) + this.battleLevel)));
        this.appendQueueStatusLore(lore);
        info.set(DataComponentTypes.CUSTOM_NAME, Text.literal((String)(String.valueOf(Formatting.GOLD) + "Select Unranked Format")));
        info.set(DataComponentTypes.LORE, new LoreComponent(lore));
        menu.setStackInSlot(4, menu.getRevision(), info);
        List<ChallengeFormat> formats = this.getOriginalFormatsForCategory(this.selectedCategory);
        for (int index = 0; index < formats.size() && index < FORMAT_SLOTS.length; ++index) {
            ChallengeFormat format = formats.get(index);
            int slot = FORMAT_SLOTS[index];
            this.formatSlotMap.put(slot, format);
            ItemStack formatItem = new ItemStack((ItemConvertible)(this.selectedCategory == ModeCategory.DUOS ? Items.NETHERITE_SWORD : Items.GOLDEN_SWORD));
            ArrayList<Text> formatLore = new ArrayList<Text>();
            formatLore.add(Text.literal((String)(String.valueOf(Formatting.WHITE) + "Format: " + format.getTitle())));
            formatLore.add(Text.literal((String)(String.valueOf(Formatting.WHITE) + "Battle size: " + format.getTotalPokemonSlots() + "v" + format.getTotalPokemonSlots())));
            if (format.getTotalPokemonSelected() != format.getTotalPokemonSlots()) {
                formatLore.add(Text.literal((String)(String.valueOf(Formatting.GRAY) + "Preview picks: " + format.getTotalPokemonSelected())));
            }
            formatLore.add(Text.literal((String)(String.valueOf(Formatting.GREEN) + "Click to queue this mode")));
            formatItem.set(DataComponentTypes.CUSTOM_NAME, Text.literal((String)(String.valueOf(Formatting.AQUA) + format.getTitle())));
            formatItem.set(DataComponentTypes.LORE, new LoreComponent(formatLore));
            menu.setStackInSlot(slot, menu.getRevision(), formatItem);
        }
    }

    private void fillQueueStatusMenu(MatchmakeMenu menu) {
        MatchmakingManager.QueueState queueState = MatchmakingManager.INSTANCE.getQueueState(this.player.getUuid());
        ItemStack info = new ItemStack((ItemConvertible)Items.CLOCK);
        ArrayList<Text> lore = new ArrayList<Text>();
        if (!queueState.queued() || queueState.queue() == null) {
            lore.add(Text.literal((String)(String.valueOf(Formatting.GRAY) + "You are currently not in matchmaking queue.")));
            lore.add(Text.literal((String)(String.valueOf(Formatting.YELLOW) + "Close this menu and open /matchmake again.")));
            info.set(DataComponentTypes.CUSTOM_NAME, Text.literal((String)(String.valueOf(Formatting.GOLD) + "Queue Status: Idle")));
            info.set(DataComponentTypes.LORE, new LoreComponent(lore));
            menu.setStackInSlot(13, menu.getRevision(), info);
            return;
        }
        String modeLabel = queueState.queue().format().name().startsWith("STANDARD_DOUBLES") ? "Duos" : "Solo";
        lore.add(Text.literal((String)(String.valueOf(Formatting.YELLOW) + "Status: " + String.valueOf(Formatting.AQUA) + "Searching for match")));
        lore.add(Text.literal((String)(String.valueOf(Formatting.YELLOW) + "Queue Type: " + String.valueOf(Formatting.WHITE) + queueState.queue().queueType().getDisplayName())));
        lore.add(Text.literal((String)(String.valueOf(Formatting.YELLOW) + "Mode: " + String.valueOf(Formatting.WHITE) + modeLabel + " " + queueState.queue().format().getTitle())));
        lore.add(Text.literal((String)(String.valueOf(Formatting.YELLOW) + "Preview: " + String.valueOf(Formatting.WHITE) + (queueState.queue().preview() ? "Preview" : "NoPreview"))));
        lore.add(Text.literal((String)(String.valueOf(Formatting.YELLOW) + "Level: " + String.valueOf(Formatting.WHITE) + queueState.queue().level())));
        lore.add(Text.literal((String)(String.valueOf(Formatting.YELLOW) + "Waiting Players: " + String.valueOf(Formatting.WHITE) + queueState.waitingOpponents())));
        lore.add(Text.literal((String)(String.valueOf(Formatting.YELLOW) + "Time Left: " + String.valueOf(Formatting.WHITE) + this.formatSeconds(queueState.secondsRemaining()))));
        info.set(DataComponentTypes.CUSTOM_NAME, Text.literal((String)(String.valueOf(Formatting.GOLD) + String.valueOf(Formatting.BOLD) + "Searching Match...")));
        info.set(DataComponentTypes.LORE, new LoreComponent(lore));
        menu.setStackInSlot(13, menu.getRevision(), info);
        ItemStack cancel = new ItemStack((ItemConvertible)Items.BARRIER);
        cancel.set(DataComponentTypes.CUSTOM_NAME, Text.literal((String)(String.valueOf(Formatting.RED) + String.valueOf(Formatting.BOLD) + "Cancel Matchmaking")));
        cancel.set(DataComponentTypes.LORE, new LoreComponent(List.of(Text.literal((String)(String.valueOf(Formatting.GRAY) + "Click to leave current queue")))));
        menu.setStackInSlot(22, menu.getRevision(), cancel);
    }

    private void fillCommonControls(MatchmakeMenu menu) {
        if (this.stage != MenuStage.SETTINGS && this.stage != MenuStage.QUEUE_STATUS) {
            ItemStack back = new ItemStack((ItemConvertible)Items.ARROW);
            back.set(DataComponentTypes.CUSTOM_NAME, Text.literal((String)(String.valueOf(Formatting.YELLOW) + "Back")));
            back.set(DataComponentTypes.LORE, new LoreComponent(List.of(Text.literal((String)(String.valueOf(Formatting.GRAY) + "Return to previous menu")))));
            menu.setStackInSlot(30, menu.getRevision(), back);
            ItemStack leaveQueue = new ItemStack((ItemConvertible)Items.BARRIER);
            leaveQueue.set(DataComponentTypes.CUSTOM_NAME, Text.literal((String)(String.valueOf(Formatting.RED) + "Leave Queue")));
            leaveQueue.set(DataComponentTypes.LORE, new LoreComponent(List.of(Text.literal((String)(String.valueOf(Formatting.GRAY) + "Cancel current matchmaking queue")))));
            menu.setStackInSlot(32, menu.getRevision(), leaveQueue);
        }
    }

    public void onMenuClick(int slotId, int button, SlotActionType clickType, PlayerEntity clickedPlayer) {
        if (!(clickedPlayer instanceof ServerPlayerEntity)) {
            return;
        }
        ServerPlayerEntity serverPlayer = (ServerPlayerEntity)clickedPlayer;
        if (!serverPlayer.getUuid().equals(this.player.getUuid())) {
            return;
        }
        if (this.stage == MenuStage.QUEUE_STATUS) {
            if (slotId == 22) {
                boolean removed = MatchmakingManager.INSTANCE.removeFromQueue(serverPlayer.getUuid());
                serverPlayer.sendMessage((Text)Text.literal((String)(removed ? String.valueOf(Formatting.YELLOW) + "You left the matchmaking queue." : String.valueOf(Formatting.GRAY) + "You are not in matchmaking queue.")), false);
                serverPlayer.closeHandledScreen();
            }
            return;
        }
        if (slotId == 32 && this.stage != MenuStage.SETTINGS) {
            boolean removed = MatchmakingManager.INSTANCE.removeFromQueue(serverPlayer.getUuid());
            serverPlayer.sendMessage((Text)Text.literal((String)(removed ? String.valueOf(Formatting.YELLOW) + "You left the matchmaking queue." : String.valueOf(Formatting.GRAY) + "You are not in matchmaking queue.")), false);
            serverPlayer.closeHandledScreen();
            return;
        }
        if (slotId == 30 && this.stage != MenuStage.SETTINGS) {
            if (this.stage == MenuStage.UNRANKED_FORMAT) {
                serverPlayer.openHandledScreen((NamedScreenHandlerFactory)new MatchmakeMenuProvider(serverPlayer, this.battleLevel, this.previewEnabled, MenuStage.UNRANKED_MODE, null));
            } else {
                serverPlayer.openHandledScreen((NamedScreenHandlerFactory)new MatchmakeMenuProvider(serverPlayer, this.battleLevel, this.previewEnabled));
            }
            return;
        }
        switch (this.stage.ordinal()) {
            case 0: {
                this.handleSettingsClick(serverPlayer, slotId);
                break;
            }
            case 1: {
                this.handleRankedClick(serverPlayer, slotId);
                break;
            }
            case 2: {
                this.handleUnrankedModeClick(serverPlayer, slotId);
                break;
            }
            case 3: {
                this.handleUnrankedFormatClick(serverPlayer, slotId);
            }
        }
    }

    private void handleSettingsClick(ServerPlayerEntity player, int slotId) {
        if (slotId == PREVIEW_TOGGLE_SLOT || slotId == LEVEL_TOGGLE_SLOT) {
            player.sendMessage((Text)Text.literal((String)(String.valueOf(Formatting.RED) + "Matchmaking is locked to Level 50 and NoPreview.")), true);
            return;
        }
        if (slotId == RANK_SLOT) {
            player.openHandledScreen((NamedScreenHandlerFactory)new MatchmakeMenuProvider(player, this.battleLevel, this.previewEnabled, MenuStage.RANKED_FORMAT, null));
            return;
        }
        if (slotId == UNRANK_SLOT) {
            player.openHandledScreen((NamedScreenHandlerFactory)new MatchmakeMenuProvider(player, this.battleLevel, this.previewEnabled, MenuStage.UNRANKED_MODE, null));
        }
    }

    private void handleRankedClick(ServerPlayerEntity player, int slotId) {
        if (slotId == 12) {
            this.attemptQueueJoin(player, ChallengeFormat.STANDARD_6V6, BattleQueueType.RANKED, "Ranked Solo 6v6");
            return;
        }
        if (slotId == 14) {
            this.attemptQueueJoin(player, ChallengeFormat.STANDARD_DOUBLES_4v4, BattleQueueType.RANKED, "Ranked Duo 4v4");
        }
    }

    private void handleUnrankedModeClick(ServerPlayerEntity player, int slotId) {
        if (slotId == 12) {
            player.openHandledScreen((NamedScreenHandlerFactory)new MatchmakeMenuProvider(player, this.battleLevel, this.previewEnabled, MenuStage.UNRANKED_FORMAT, ModeCategory.SOLO));
            return;
        }
        if (slotId == 14) {
            player.openHandledScreen((NamedScreenHandlerFactory)new MatchmakeMenuProvider(player, this.battleLevel, this.previewEnabled, MenuStage.UNRANKED_FORMAT, ModeCategory.DUOS));
        }
    }

    private void handleUnrankedFormatClick(ServerPlayerEntity player, int slotId) {
        ChallengeFormat selectedFormat = this.formatSlotMap.get(slotId);
        if (selectedFormat == null) {
            return;
        }
        this.attemptQueueJoin(player, selectedFormat, BattleQueueType.UNRANKED, "Unranked " + selectedFormat.getTitle());
    }

    private void attemptQueueJoin(ServerPlayerEntity player, ChallengeFormat format, BattleQueueType queueType, String joinedLabel) {
        MatchmakingManager.QueueJoinResult result = MatchmakingManager.INSTANCE.joinQueue(player, format, queueType, this.battleLevel, this.previewEnabled);
        if (!result.success()) {
            MutableText message = Text.literal((String)(String.valueOf(Formatting.RED) + result.message()));
            player.sendMessage((Text)message, false);
            player.sendMessage((Text)message);
            return;
        }
        if (result.alreadyQueued()) {
            MutableText message = Text.literal((String)(String.valueOf(Formatting.YELLOW) + "You are already queued: " + result.queue().format().getTitle() + " (" + result.queue().queueType().getDisplayName() + ")"));
            player.sendMessage((Text)message, false);
            player.sendMessage((Text)message);
            player.closeHandledScreen();
            return;
        }
        if (result.matched()) {
            MutableText message = Text.literal((String)(String.valueOf(Formatting.GREEN) + "Match found against " + result.opponentName() + "! Preparing battle..."));
            player.sendMessage((Text)message, false);
            player.sendMessage((Text)message);
            player.closeHandledScreen();
            return;
        }
        MutableText message = Text.literal((String)(String.valueOf(Formatting.AQUA) + "Joined queue: " + joinedLabel));
        player.sendMessage((Text)message, false);
        player.sendMessage((Text)message);
        if (!queueType.isRanked()) {
            player.sendMessage((Text)Text.literal((String)(String.valueOf(Formatting.YELLOW) + "If no player is found, an unranked bot trainer can start after the fallback wait. No ELO is counted.")), false);
        } else {
            player.sendMessage((Text)Text.literal((String)(String.valueOf(Formatting.GOLD) + "If no same-rank player is found, a ranked bot trainer can start after the fallback wait.")), false);
        }
        player.closeHandledScreen();
    }

    private List<ChallengeFormat> getOriginalFormatsForCategory(ModeCategory category) {
        if (category == null) {
            return List.of();
        }
        if (category == ModeCategory.SOLO) {
            return List.of(ChallengeFormat.STANDARD_1V1, ChallengeFormat.STANDARD_2V2, ChallengeFormat.STANDARD_3V3, ChallengeFormat.STANDARD_4V4, ChallengeFormat.STANDARD_5V5, ChallengeFormat.STANDARD_6V6);
        }
        return List.of(ChallengeFormat.STANDARD_DOUBLES_2v2, ChallengeFormat.STANDARD_DOUBLES_3v3, ChallengeFormat.STANDARD_DOUBLES_4v4, ChallengeFormat.STANDARD_DOUBLES_5V5, ChallengeFormat.STANDARD_DOUBLES_6V6);
    }

    private void appendQueueStatusLore(List<Text> lore) {
        MatchmakingManager.QueueState state = MatchmakingManager.INSTANCE.getQueueState(this.player.getUuid());
        if (!state.queued() || state.queue() == null) {
            lore.add((Text)Text.literal((String)(String.valueOf(Formatting.GRAY) + "Queue Status: Idle")));
            return;
        }
        lore.add((Text)Text.literal((String)(String.valueOf(Formatting.AQUA) + "Queue Status: Waiting")));
        lore.add((Text)Text.literal((String)(String.valueOf(Formatting.WHITE) + "Current: " + state.queue().format().getTitle() + " (" + state.queue().queueType().getDisplayName() + ")")));
        lore.add((Text)Text.literal((String)(String.valueOf(Formatting.WHITE) + "Waiting players: " + state.waitingOpponents())));
        lore.add((Text)Text.literal((String)(String.valueOf(Formatting.WHITE) + "Time left: " + this.formatSeconds(state.secondsRemaining()))));
    }

    private String formatSeconds(int seconds) {
        int safe = Math.max(0, seconds);
        int minutes = safe / 60;
        int remaining = safe % 60;
        return String.format("%d:%02d", minutes, remaining);
    }

    private int normalizeBattleLevel(int rawLevel) {
        return FIXED_MATCH_LEVEL;
    }

    private static enum MenuStage {
        SETTINGS,
        RANKED_FORMAT,
        UNRANKED_MODE,
        UNRANKED_FORMAT,
        QUEUE_STATUS;

    }

    private static enum ModeCategory {
        SOLO,
        DUOS;

    }
}
