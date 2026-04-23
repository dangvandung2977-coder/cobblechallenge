/*
 * Decompiled with CFR 0.152.
 */
package com.turtlehoarder.cobblemonchallenge.common.gui;

import com.turtlehoarder.cobblemonchallenge.common.battle.ChallengeFormat;
import com.turtlehoarder.cobblemonchallenge.common.command.ChallengeCommand;
import com.turtlehoarder.cobblemonchallenge.common.gui.BattleModeMenu;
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

public class BattleModeMenuProvider
implements NamedScreenHandlerFactory {
    private static final int[] FORMAT_SLOTS = new int[]{10, 11, 12, 13, 14, 15};
    private static final int SOLO_SLOT = 11;
    private static final int DOUBLE_SLOT = 15;
    private static final int BACK_SLOT = 31;
    private final ServerPlayerEntity challenger;
    private final ServerPlayerEntity challenged;
    private final int battleLevel;
    private final boolean previewEnabled;
    private final MenuStage stage;
    private final Map<Integer, ChallengeFormat> slotFormats = new LinkedHashMap<Integer, ChallengeFormat>();

    public BattleModeMenuProvider(ServerPlayerEntity challenger, ServerPlayerEntity challenged, int battleLevel, boolean previewEnabled) {
        this(challenger, challenged, battleLevel, previewEnabled, MenuStage.CATEGORY);
    }

    private BattleModeMenuProvider(ServerPlayerEntity challenger, ServerPlayerEntity challenged, int battleLevel, boolean previewEnabled, MenuStage stage) {
        this.challenger = challenger;
        this.challenged = challenged;
        this.battleLevel = battleLevel;
        this.previewEnabled = previewEnabled;
        this.stage = stage;
    }

    @NotNull
    public Text getDisplayName() {
        return switch (this.stage.ordinal()) {
            default -> throw new MatchException(null, null);
            case 0 -> Text.literal((String)"Challenge Queue: Pick Battle Type");
            case 1 -> Text.literal((String)"Challenge Queue: Solo Formats");
            case 2 -> Text.literal((String)"Challenge Queue: Double Formats");
        };
    }

    @Nullable
    public ScreenHandler createMenu(int containerId, PlayerInventory inventory, PlayerEntity player) {
        BattleModeMenu menu = new BattleModeMenu(this, containerId, inventory);
        this.fillBackground(menu);
        this.fillHeader(menu);
        if (this.stage == MenuStage.CATEGORY) {
            this.fillCategoryButtons(menu);
        } else {
            this.fillFormatButtons(menu);
            this.fillBackButton(menu);
        }
        return menu;
    }

    private void fillBackground(BattleModeMenu menu) {
        for (int slot = 0; slot < 36; ++slot) {
            ItemStack filler = slot < 9 ? new ItemStack((ItemConvertible)Items.CYAN_STAINED_GLASS_PANE) : (slot >= 27 ? new ItemStack((ItemConvertible)Items.BLUE_STAINED_GLASS_PANE) : new ItemStack((ItemConvertible)Items.BLACK_STAINED_GLASS_PANE));
            filler.set(DataComponentTypes.CUSTOM_NAME, Text.literal((String)(String.valueOf(Formatting.DARK_GRAY) + " ")));
            menu.setStackInSlot(slot, menu.getRevision(), filler);
        }
    }

    private void fillHeader(BattleModeMenu menu) {
        ItemStack info = new ItemStack((ItemConvertible)Items.BOOK);
        ArrayList<Text> lore = new ArrayList<Text>();
        lore.add(Text.literal((String)(String.valueOf(Formatting.YELLOW) + "Target: " + String.valueOf(Formatting.WHITE) + this.challenged.getGameProfile().getName())));
        lore.add(Text.literal((String)(String.valueOf(Formatting.YELLOW) + "Level: " + String.valueOf(Formatting.WHITE) + this.battleLevel)));
        lore.add(Text.literal((String)(String.valueOf(Formatting.YELLOW) + "Preview: " + String.valueOf(Formatting.WHITE) + (this.previewEnabled ? "Enabled" : "Disabled"))));
        lore.add(Text.literal((String)(String.valueOf(Formatting.GREEN) + "Left click = Unranked")));
        lore.add(Text.literal((String)(String.valueOf(Formatting.LIGHT_PURPLE) + "Right click = Ranked")));
        info.set(DataComponentTypes.CUSTOM_NAME, Text.literal((String)(String.valueOf(Formatting.GOLD) + "Challenge Control Panel")));
        info.set(DataComponentTypes.LORE, new LoreComponent(lore));
        menu.setStackInSlot(4, menu.getRevision(), info);
    }

    private void fillCategoryButtons(BattleModeMenu menu) {
        ItemStack soloItem = new ItemStack((ItemConvertible)Items.IRON_SWORD);
        soloItem.set(DataComponentTypes.CUSTOM_NAME, Text.literal((String)(String.valueOf(Formatting.AQUA) + String.valueOf(Formatting.BOLD) + "Solo Queue")));
        soloItem.set(DataComponentTypes.LORE, new LoreComponent(List.of(Text.literal((String)(String.valueOf(Formatting.WHITE) + "Formats: 1v1, 2v2, 3v3, 4v4, 5v5, 6v6")), Text.literal((String)(String.valueOf(Formatting.YELLOW) + "Click to continue")))));
        menu.setStackInSlot(11, menu.getRevision(), soloItem);
        ItemStack doubleItem = new ItemStack((ItemConvertible)Items.DIAMOND_SWORD);
        doubleItem.set(DataComponentTypes.CUSTOM_NAME, Text.literal((String)(String.valueOf(Formatting.LIGHT_PURPLE) + String.valueOf(Formatting.BOLD) + "Double Queue")));
        doubleItem.set(DataComponentTypes.LORE, new LoreComponent(List.of(Text.literal((String)(String.valueOf(Formatting.WHITE) + "Formats: Doubles 2v2 to 6v6")), Text.literal((String)(String.valueOf(Formatting.YELLOW) + "Click to continue")))));
        menu.setStackInSlot(15, menu.getRevision(), doubleItem);
    }

    private void fillFormatButtons(BattleModeMenu menu) {
        this.slotFormats.clear();
        List<ChallengeFormat> formats = this.getFormatsForCurrentStage();
        for (int index = 0; index < formats.size() && index < FORMAT_SLOTS.length; ++index) {
            ChallengeFormat format = formats.get(index);
            int slot = FORMAT_SLOTS[index];
            this.slotFormats.put(slot, format);
            ItemStack formatItem = new ItemStack((ItemConvertible)(this.stage == MenuStage.DOUBLE_FORMATS ? Items.NETHERITE_SWORD : Items.GOLDEN_SWORD));
            ArrayList<Text> lore = new ArrayList<Text>();
            lore.add(Text.literal((String)(String.valueOf(Formatting.WHITE) + "Battle size: " + format.getTotalPokemonSlots() + "v" + format.getTotalPokemonSlots())));
            if (format.getTotalPokemonSelected() != format.getTotalPokemonSlots()) {
                lore.add(Text.literal((String)(String.valueOf(Formatting.GRAY) + "Preview picks: " + format.getTotalPokemonSelected())));
            }
            lore.add(Text.literal((String)(String.valueOf(Formatting.GRAY) + "Battle type: " + format.getTitle())));
            lore.add(Text.literal((String)(String.valueOf(Formatting.GREEN) + "Left click: Start Unranked")));
            lore.add(Text.literal((String)(String.valueOf(Formatting.LIGHT_PURPLE) + "Right click: Start Ranked")));
            formatItem.set(DataComponentTypes.CUSTOM_NAME, Text.literal((String)(String.valueOf(Formatting.AQUA) + format.getTitle())));
            formatItem.set(DataComponentTypes.LORE, new LoreComponent(lore));
            menu.setStackInSlot(slot, menu.getRevision(), formatItem);
        }
    }

    private void fillBackButton(BattleModeMenu menu) {
        ItemStack backButton = new ItemStack((ItemConvertible)Items.ARROW);
        backButton.set(DataComponentTypes.CUSTOM_NAME, Text.literal((String)(String.valueOf(Formatting.YELLOW) + "Back to Mode Selection")));
        backButton.set(DataComponentTypes.LORE, new LoreComponent(List.of(Text.literal((String)(String.valueOf(Formatting.GRAY) + "Return to Solo / Double menu")))));
        menu.setStackInSlot(31, menu.getRevision(), backButton);
    }

    private List<ChallengeFormat> getFormatsForCurrentStage() {
        if (this.stage == MenuStage.SOLO_FORMATS) {
            return List.of(ChallengeFormat.STANDARD_1V1, ChallengeFormat.STANDARD_2V2, ChallengeFormat.STANDARD_3V3, ChallengeFormat.STANDARD_4V4, ChallengeFormat.STANDARD_5V5, ChallengeFormat.STANDARD_6V6);
        }
        return List.of(ChallengeFormat.STANDARD_DOUBLES_2v2, ChallengeFormat.STANDARD_DOUBLES_3v3, ChallengeFormat.STANDARD_DOUBLES_4v4, ChallengeFormat.STANDARD_DOUBLES_5V5, ChallengeFormat.STANDARD_DOUBLES_6V6);
    }

    public void onMenuClick(int slotId, int button, SlotActionType clickType, PlayerEntity player) {
        if (!(player instanceof ServerPlayerEntity)) {
            return;
        }
        ServerPlayerEntity serverPlayer = (ServerPlayerEntity)player;
        if (this.stage == MenuStage.CATEGORY) {
            if (slotId == 11) {
                serverPlayer.openHandledScreen((NamedScreenHandlerFactory)new BattleModeMenuProvider(this.challenger, this.challenged, this.battleLevel, this.previewEnabled, MenuStage.SOLO_FORMATS));
                return;
            }
            if (slotId == 15) {
                serverPlayer.openHandledScreen((NamedScreenHandlerFactory)new BattleModeMenuProvider(this.challenger, this.challenged, this.battleLevel, this.previewEnabled, MenuStage.DOUBLE_FORMATS));
            }
            return;
        }
        if (slotId == 31) {
            serverPlayer.openHandledScreen((NamedScreenHandlerFactory)new BattleModeMenuProvider(this.challenger, this.challenged, this.battleLevel, this.previewEnabled, MenuStage.CATEGORY));
            return;
        }
        ChallengeFormat selectedFormat = this.slotFormats.get(slotId);
        if (selectedFormat == null) {
            return;
        }
        BattleQueueType queueType = button == 1 ? BattleQueueType.RANKED : BattleQueueType.UNRANKED;
        int result = ChallengeCommand.sendChallengeFromMenu(this.challenger, this.challenged, this.battleLevel, this.previewEnabled, selectedFormat, queueType);
        if (result == 1) {
            serverPlayer.closeHandledScreen();
        }
    }

    private static enum MenuStage {
        CATEGORY,
        SOLO_FORMATS,
        DOUBLE_FORMATS;

    }
}

