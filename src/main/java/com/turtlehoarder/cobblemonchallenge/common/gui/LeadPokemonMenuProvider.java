/*
 * Decompiled with CFR 0.152.
 */
package com.turtlehoarder.cobblemonchallenge.common.gui;

import com.cobblemon.mod.common.Cobblemon;
import com.cobblemon.mod.common.CobblemonItems;
import com.cobblemon.mod.common.api.storage.party.PartyStore;
import com.cobblemon.mod.common.api.storage.party.PlayerPartyStore;
import com.cobblemon.mod.common.battles.pokemon.BattlePokemon;
import com.cobblemon.mod.common.item.PokemonItem;
import com.cobblemon.mod.common.pokemon.Pokemon;
import com.turtlehoarder.cobblemonchallenge.common.command.ChallengeCommand;
import com.turtlehoarder.cobblemonchallenge.common.gui.LeadPokemonMenu;
import com.turtlehoarder.cobblemonchallenge.common.gui.LeadPokemonSelectionController;
import com.turtlehoarder.cobblemonchallenge.common.gui.LeadPokemonSelectionSession;
import com.turtlehoarder.cobblemonchallenge.common.gui.LeadPokemonStaticMappings;
import com.turtlehoarder.cobblemonchallenge.common.util.ChallengeUtil;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import net.minecraft.block.Blocks;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemConvertible;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.NamedScreenHandlerFactory;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Unit;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class LeadPokemonMenuProvider
implements NamedScreenHandlerFactory {
    private static final int READY_BUTTON_SLOT = 49;
    private static final int RIVAL_STATUS_SLOT = 4;
    private final ServerPlayerEntity selector;
    private final ServerPlayerEntity rival;
    private final PartyStore botRivalParty;
    private final String botRivalName;
    private PartyStore p1Party;
    private int rivalSelectedPokemon = 0;
    private final LeadPokemonSelectionController selectionSession;
    private boolean guiModifierFlag = false;
    private MenuState menuState = MenuState.WAITING_FOR_BOTH;
    private LeadPokemonMenu openedMenu;
    public List<Integer> selectedSlots = new ArrayList<Integer>();
    private boolean readyLockedIn = false;
    private boolean rivalReady = false;
    private ChallengeCommand.ChallengeRequest request;

    public LeadPokemonMenuProvider(LeadPokemonSelectionSession wrapper, ServerPlayerEntity selector, ServerPlayerEntity rivalPlayer, ChallengeCommand.ChallengeRequest request) {
        this.selector = selector;
        this.rival = rivalPlayer;
        this.botRivalParty = null;
        this.botRivalName = "";
        this.selectionSession = wrapper;
        this.request = request;
    }

    public LeadPokemonMenuProvider(LeadPokemonSelectionController wrapper, ServerPlayerEntity selector, String rivalName, PartyStore rivalParty, ChallengeCommand.ChallengeRequest request) {
        this.selector = selector;
        this.rival = null;
        this.botRivalParty = rivalParty;
        this.botRivalName = rivalName == null || rivalName.isBlank() ? "Ranked Bot" : rivalName;
        this.selectionSession = wrapper;
        this.request = request;
    }

    private static Text getPokemonDisplayName(Pokemon pokemon) {
        // Rebuilt compatibility patch: Cobblemon 1.7.x removed the Java no-arg getDisplayName().
        return pokemon.getDisplayName(false);
    }

    private boolean isBotRival() {
        return this.rival == null;
    }

    private String getRivalDisplayName() {
        return this.isBotRival() ? this.botRivalName : this.rival.getDisplayName().getString();
    }

    private String getRivalProfileName() {
        return this.isBotRival() ? this.botRivalName : this.rival.getGameProfile().getName();
    }

    private PartyStore getRivalParty() {
        return this.isBotRival() ? this.botRivalParty : Cobblemon.INSTANCE.getStorage().getParty(this.rival);
    }

    @NotNull
    public Text getDisplayName() {
        if (this.request.format().getTotalPokemonSelected() == 1) {
            return Text.literal((String)"Select your Lead Pokemon");
        }
        return Text.literal((String)"Select %d Pokemon for %s".formatted(this.request.format().getTotalPokemonSelected(), this.request.format().getTitle()));
    }

    @Nullable
    public ScreenHandler createMenu(int pContainerId, PlayerInventory pPlayerInventory, PlayerEntity pPlayer) {
        LeadPokemonMenu leadPokemonMenu = new LeadPokemonMenu(this, pContainerId, pPlayerInventory);
        this.setupPokemonRepresentation(leadPokemonMenu);
        this.openedMenu = leadPokemonMenu;
        return leadPokemonMenu;
    }

    private void setupPokemonRepresentation(LeadPokemonMenu leadPokemonMenu) {
        Pokemon pokemon;
        int itemSlot;
        int x;
        this.p1Party = Cobblemon.INSTANCE.getStorage().getParty(this.selector);
        PartyStore p2Party = this.getRivalParty();
        this.setupGlassFiller(leadPokemonMenu);
        for (x = 0; x < this.p1Party.size(); ++x) {
            itemSlot = x * 9;
            pokemon = this.p1Party.get(x);
            if (pokemon == null) continue;
            BattlePokemon copy = BattlePokemon.Companion.safeCopyOf(pokemon);
            pokemon = ChallengeUtil.applyFormatTransformations(this.request.format(), copy, this.request.level()).getEffectedPokemon();
            ItemStack pokemonItem = PokemonItem.from((Pokemon)pokemon, (int)1);
            pokemonItem.set(DataComponentTypes.CUSTOM_NAME, Text.literal((String)(String.valueOf(Formatting.AQUA) + String.format("%s (lvl%d)", LeadPokemonMenuProvider.getPokemonDisplayName(pokemon).getString(), this.request.level()))));
            LoreComponent pokemonLoreTag = ChallengeUtil.generateLoreTagForPokemon(pokemon);
            pokemonItem.set(DataComponentTypes.LORE, pokemonLoreTag);
            leadPokemonMenu.setStackInSlot(itemSlot, leadPokemonMenu.getRevision(), pokemonItem);
        }
        for (x = 0; p2Party != null && x < p2Party.size(); ++x) {
            ItemStack pokemonItem;
            itemSlot = x * 9 + 8;
            pokemon = p2Party.get(x);
            if (pokemon == null) continue;
            if (this.selectionSession.teamPreviewOn()) {
                pokemonItem = PokemonItem.from((Pokemon)pokemon, (int)1);
                pokemonItem.set(DataComponentTypes.CUSTOM_NAME, Text.literal((String)(String.valueOf(Formatting.RED) + String.format("%s's %s (lvl%d)", this.getRivalDisplayName(), LeadPokemonMenuProvider.getPokemonDisplayName(pokemon).getString(), this.request.level()))));
                leadPokemonMenu.setStackInSlot(itemSlot, leadPokemonMenu.getRevision(), pokemonItem);
                continue;
            }
            pokemonItem = new ItemStack((ItemConvertible)CobblemonItems.POKE_BALL);
            pokemonItem.set(DataComponentTypes.HIDE_ADDITIONAL_TOOLTIP, Unit.INSTANCE);
            pokemonItem.set(DataComponentTypes.CUSTOM_NAME, Text.literal((String)(String.valueOf(Formatting.RED) + String.format("%s's Pokemon", this.getRivalDisplayName()))));
            leadPokemonMenu.setStackInSlot(itemSlot, leadPokemonMenu.getRevision(), pokemonItem);
        }
        this.setupReadyControls(leadPokemonMenu);
    }

    private void setGlassDisplayName(ItemStack s, int secondsLeft) {
        s.set(DataComponentTypes.CUSTOM_NAME, Text.literal((String)(String.valueOf(Formatting.AQUA) + String.format("Seconds left to choose: %d", secondsLeft))));
        LoreComponent glassLoreTag = this.generateLoreTagForGlass(s);
        s.set(DataComponentTypes.LORE, glassLoreTag);
    }

    private LoreComponent generateLoreTagForGlass(ItemStack s) {
        ArrayList<Text> components = new ArrayList<Text>();
        MutableText additionalInformation = this.menuState == MenuState.WAITING_FOR_RIVAL ? Text.literal((String)(String.valueOf(Formatting.WHITE) + String.format("Waiting on %s...", this.getRivalDisplayName()))) : (this.menuState == MenuState.WAITING_FOR_PLAYER ? (this.request.format().getTotalPokemonSelected() == 1 ? Text.literal((String)(String.valueOf(Formatting.WHITE) + "Waiting on you to select Lead...")) : Text.literal((String)(String.valueOf(Formatting.WHITE) + "Waiting on you to select %d pokemon...".formatted(this.request.format().getTotalPokemonSelected())))) : Text.literal((String)(String.valueOf(Formatting.WHITE) + "Waiting on both players to select leads...")));
        components.add(additionalInformation);
        return new LoreComponent(components);
    }

    private void setupGlassFiller(LeadPokemonMenu leadPokemonMenu) {
        int timeLeft = (int)Math.ceil((float)(this.selectionSession.getCreationTimeMillis() + (long)LeadPokemonSelectionSession.LEAD_TIMEOUT_MILLIS - System.currentTimeMillis()) / 1000.0f);
        for (int column = 1; column <= 7; ++column) {
            for (int row = 0; row < 6; ++row) {
                int itemSlot = row * 9 + column;
                ItemStack itemFiller = column == 1 ? ((row + (this.guiModifierFlag ? 0 : 1)) % 2 == 0 || this.menuState == MenuState.WAITING_FOR_RIVAL ? new ItemStack((ItemConvertible)Items.LIME_STAINED_GLASS_PANE) : new ItemStack((ItemConvertible)Items.GREEN_STAINED_GLASS_PANE)) : (column == 7 ? ((row + (this.guiModifierFlag ? 0 : 1)) % 2 == 0 || this.menuState == MenuState.WAITING_FOR_PLAYER ? new ItemStack((ItemConvertible)Items.PINK_STAINED_GLASS_PANE) : new ItemStack((ItemConvertible)Items.RED_STAINED_GLASS_PANE)) : new ItemStack((ItemConvertible)Items.GRAY_STAINED_GLASS_PANE));
                this.setGlassDisplayName(itemFiller, timeLeft);
                leadPokemonMenu.setStackInSlot(itemSlot, leadPokemonMenu.getRevision(), itemFiller);
            }
        }
    }

    private void setupPokemonSelection(LeadPokemonMenu leadPokemonMenu) {
        int timeLeft = (int)Math.ceil((float)(this.selectionSession.getCreationTimeMillis() + (long)LeadPokemonSelectionSession.LEAD_TIMEOUT_MILLIS - System.currentTimeMillis()) / 1000.0f);
        if (this.request.format().getTotalPokemonSelected() == 1) {
            if (!this.selectedSlots.isEmpty()) {
                Pokemon selectedPokemon = this.p1Party.get(this.selectedSlots.getFirst().intValue());
                ItemStack glassFiller = new ItemStack(ChallengeUtil.getDisplayBlockForPokemon(selectedPokemon));
                this.setGlassDisplayName(glassFiller, timeLeft);
                leadPokemonMenu.setItemSlotMulti(glassFiller, 12, 30, 20);
                ItemStack pokemonFiller = PokemonItem.from((Pokemon)selectedPokemon, (int)1);
                pokemonFiller.set(DataComponentTypes.CUSTOM_NAME, Text.literal((String)(String.valueOf(Formatting.GREEN) + String.format("You've selected %s as your lead", LeadPokemonMenuProvider.getPokemonDisplayName(selectedPokemon).getString()))));
                leadPokemonMenu.setStackInSlot(21, leadPokemonMenu.getRevision(), pokemonFiller);
            }
            if (this.rivalSelectedPokemon == this.selectionSession.getMaxPokemonSelection()) {
                ItemStack glassFiller = new ItemStack((ItemConvertible)Blocks.WHITE_STAINED_GLASS_PANE);
                this.setGlassDisplayName(glassFiller, timeLeft);
                leadPokemonMenu.setItemSlotMulti(glassFiller, 23, 13, 31);
                ItemStack pokeballFiller = new ItemStack((ItemConvertible)CobblemonItems.POKE_BALL);
                pokeballFiller.set(DataComponentTypes.HIDE_ADDITIONAL_TOOLTIP, Unit.INSTANCE);
                pokeballFiller.set(DataComponentTypes.CUSTOM_NAME, Text.literal((String)(String.valueOf(Formatting.RED) + String.format("%s has selected their lead", this.getRivalDisplayName()))));
                leadPokemonMenu.setStackInSlot(22, leadPokemonMenu.getRevision(), pokeballFiller);
            }
        } else {
            Map<Integer, Integer> allySlotMap = LeadPokemonStaticMappings.getPositionAllyMap(this.request);
            Map<Integer, Integer> rivalSlotMap = LeadPokemonStaticMappings.getPositionRivalMap(this.request);
            for (int rivalSelectedNumber = 0; rivalSelectedNumber < this.rivalSelectedPokemon; ++rivalSelectedNumber) {
                ItemStack pokeballFiller = new ItemStack((ItemConvertible)CobblemonItems.POKE_BALL);
                pokeballFiller.set(DataComponentTypes.HIDE_ADDITIONAL_TOOLTIP, Unit.INSTANCE);
                pokeballFiller.set(DataComponentTypes.CUSTOM_NAME, Text.literal((String)(String.valueOf(Formatting.RED) + String.format("%s has selected Pokemon #" + (rivalSelectedNumber + 1), this.getRivalDisplayName()))));
                leadPokemonMenu.setStackInSlot(rivalSlotMap.get(rivalSelectedNumber + 1), leadPokemonMenu.getRevision(), pokeballFiller);
            }
            for (int selectedNumber = 0; selectedNumber < this.selectedSlots.size(); ++selectedNumber) {
                Pokemon selectedPokemon = this.p1Party.get(this.selectedSlots.get(selectedNumber).intValue());
                ItemStack pokemonFiller = PokemonItem.from((Pokemon)selectedPokemon, (int)1);
                pokemonFiller.set(DataComponentTypes.CUSTOM_NAME, Text.literal((String)(String.valueOf(Formatting.GREEN) + String.format("You've selected %s as Pokemon #" + (selectedNumber + 1), LeadPokemonMenuProvider.getPokemonDisplayName(selectedPokemon).getString()))));
                ArrayList<Text> components = new ArrayList<Text>();
                if (selectedNumber == 0 && this.request.format().getBattleType().getSlotsPerActor() == 1) {
                    components.add(Text.literal((String)String.format(String.valueOf(Formatting.GOLD) + "This is your lead", new Object[0])));
                }
                if (this.selectedSlots.size() < this.request.format().getTotalPokemonSelected()) {
                    components.add(Text.literal((String)String.format(String.valueOf(Formatting.YELLOW) + "Click to unselect pokemmon", new Object[0])));
                }
                pokemonFiller.set(DataComponentTypes.LORE, new LoreComponent(components));
                leadPokemonMenu.setStackInSlot(allySlotMap.get(selectedNumber + 1), leadPokemonMenu.getRevision(), pokemonFiller);
            }
            ItemStack lockinGlassFillerAlly = new ItemStack((ItemConvertible)Blocks.WHITE_STAINED_GLASS_PANE);
            ItemStack lockinGlassFillerRival = new ItemStack((ItemConvertible)Blocks.WHITE_STAINED_GLASS_PANE);
            this.setGlassDisplayName(lockinGlassFillerAlly, timeLeft);
            this.setGlassDisplayName(lockinGlassFillerRival, timeLeft);
            if (this.isLockedIn()) {
                leadPokemonMenu.setItemSlotMulti(lockinGlassFillerAlly, LeadPokemonStaticMappings.getLockinGlassPositionAlly(this.request));
            }
            if (this.isRivalLockedIn()) {
                leadPokemonMenu.setItemSlotMulti(lockinGlassFillerRival, LeadPokemonStaticMappings.getLockinGlassPositionRival(this.request));
            }
        }
        this.setupReadyControls(leadPokemonMenu);
    }

    protected void onGeneralMenuClick(LeadPokemonMenu menu, int pSlotId) {
        if (pSlotId == 49) {
            this.toggleReady();
            return;
        }
        if (pSlotId == 4) {
            return;
        }
        Map<Integer, Integer> allyMap = LeadPokemonStaticMappings.getPositionAllyMap(this.request);
        Collection<Integer> possiblePositions = allyMap.values();
        if (possiblePositions != null && possiblePositions.contains(pSlotId) && !this.readyLockedIn) {
            int selectedSlot = -1;
            for (Map.Entry<Integer, Integer> entry : allyMap.entrySet()) {
                int slot = entry.getKey();
                int menuSlot = entry.getValue();
                if (menuSlot != pSlotId) continue;
                selectedSlot = slot;
                break;
            }
            if (selectedSlot != -1 && selectedSlot <= this.selectedSlots.size()) {
                this.selectedSlots.remove(selectedSlot - 1);
                this.refreshInnerGuiItems();
                this.selectionSession.onPokemonUnselected(this);
            }
        }
    }

    protected void onSelectPokemonSlot(LeadPokemonMenu menu, int slotId) {
        Pokemon selectedPokemon;
        if (this.request.format().getTotalPokemonSelected() == 1 && !this.readyLockedIn && !this.selectedSlots.isEmpty() && this.selectedSlots.getFirst() != slotId) {
            Pokemon replacePokemon = this.p1Party.get(slotId);
            if (replacePokemon != null) {
                this.selectedSlots.clear();
                this.selectedSlots.add(slotId);
                this.refreshInnerGuiItems();
                this.selectionSession.onPokemonSelected(this);
                this.updateMenuState();
            }
            return;
        }
        if (this.selectedSlots.size() < this.selectionSession.getMaxPokemonSelection() && (selectedPokemon = this.p1Party.get(slotId)) != null && !this.selectedSlots.contains(slotId)) {
            this.selectedSlots.add(slotId);
            if (this.readyLockedIn && !this.isLockedIn()) {
                this.readyLockedIn = false;
                this.selectionSession.onReadyStateChanged(this);
            }
            this.refreshInnerGuiItems();
            this.selectionSession.onPokemonSelected(this);
            this.updateMenuState();
        }
    }

    private void refreshInnerGuiItems() {
        if (this.openedMenu == null) {
            return;
        }
        this.setupGlassFiller(this.openedMenu);
        this.setupPokemonSelection(this.openedMenu);
    }

    public void timedGuiUpdate() {
        if (this.openedMenu == null) {
            return;
        }
        this.guiModifierFlag = !this.guiModifierFlag;
        this.refreshInnerGuiItems();
    }

    public void forceCloseMenu() {
        if (this.openedMenu != null) {
            this.openedMenu.invalidateMenu();
        }
    }

    protected void onPlayerCloseContainer() {
        this.selectionSession.onPlayerCloseMenu(this.selector);
    }

    private void updateMenuState() {
        this.menuState = this.rivalSelectedPokemon == this.selectionSession.getMaxPokemonSelection() && this.selectedSlots.size() < this.selectionSession.getMaxPokemonSelection() ? MenuState.WAITING_FOR_PLAYER : (this.selectedSlots.size() == this.selectionSession.getMaxPokemonSelection() && this.rivalSelectedPokemon < this.selectionSession.getMaxPokemonSelection() ? MenuState.WAITING_FOR_RIVAL : MenuState.WAITING_FOR_BOTH);
    }

    public void updateRivalCount(int newCount) {
        this.rivalSelectedPokemon = newCount;
        this.updateMenuState();
        this.refreshInnerGuiItems();
    }

    public void updateRivalReady(boolean ready) {
        this.rivalReady = ready;
        this.refreshInnerGuiItems();
    }

    public void forceRefreshMenu() {
        this.refreshInnerGuiItems();
    }

    public boolean hasOpenedMenu() {
        return this.openedMenu != null;
    }

    public void autoSelectRandomSlots() {
        PlayerPartyStore party = Cobblemon.INSTANCE.getStorage().getParty(this.selector);
        ArrayList<Integer> availableSlots = new ArrayList<Integer>();
        for (int slot = 0; slot < party.size(); ++slot) {
            if (party.get(slot) == null || this.selectedSlots.contains(slot)) continue;
            availableSlots.add(slot);
        }
        Collections.shuffle(availableSlots);
        Iterator iterator = availableSlots.iterator();
        while (iterator.hasNext()) {
            int slot = (Integer)iterator.next();
            if (this.selectedSlots.size() >= this.selectionSession.getMaxPokemonSelection()) break;
            this.selectedSlots.add(slot);
        }
        this.forceRefreshMenu();
    }

    public void autoReadyWithRandom() {
        this.autoSelectRandomSlots();
        this.readyLockedIn = true;
        this.selectionSession.onReadyStateChanged(this);
    }

    public boolean isReadyLockedIn() {
        return this.readyLockedIn;
    }

    private boolean isRivalLockedIn() {
        return this.rivalReady;
    }

    private boolean isLockedIn() {
        return this.selectedSlots.size() == this.request.format().getTotalPokemonSelected();
    }

    private void toggleReady() {
        if (!this.isLockedIn()) {
            this.selector.sendMessage((Text)Text.literal((String)(String.valueOf(Formatting.RED) + "Select all required Pokemon first, then click Ready.")), true);
            return;
        }
        this.readyLockedIn = !this.readyLockedIn;
        this.selectionSession.onReadyStateChanged(this);
        this.selector.sendMessage((Text)Text.literal((String)(this.readyLockedIn ? String.valueOf(Formatting.GREEN) + "You are now READY." : String.valueOf(Formatting.YELLOW) + "You are no longer ready.")), true);
        this.refreshInnerGuiItems();
    }

    private void setupReadyControls(LeadPokemonMenu leadPokemonMenu) {
        ItemStack readyButton = this.readyLockedIn ? new ItemStack((ItemConvertible)Items.LIME_WOOL) : (this.isLockedIn() ? new ItemStack((ItemConvertible)Items.YELLOW_WOOL) : new ItemStack((ItemConvertible)Items.RED_WOOL));
        String readyState = this.readyLockedIn ? "READY" : (this.isLockedIn() ? "CLICK TO READY" : "NOT READY");
        ArrayList<Text> readyLore = new ArrayList<Text>();
        readyLore.add(Text.literal((String)(String.valueOf(Formatting.WHITE) + "Selected: " + String.valueOf(Formatting.AQUA) + this.selectedSlots.size() + "/" + this.request.format().getTotalPokemonSelected())));
        readyLore.add(Text.literal((String)(String.valueOf(Formatting.WHITE) + "Status: " + (this.readyLockedIn ? String.valueOf(Formatting.GREEN) + "READY" : String.valueOf(Formatting.YELLOW) + "WAITING"))));
        readyLore.add(Text.literal((String)(String.valueOf(Formatting.GRAY) + "Click to toggle ready")));
        readyButton.set(DataComponentTypes.CUSTOM_NAME, Text.literal((String)(String.valueOf(Formatting.GOLD) + String.valueOf(Formatting.BOLD) + "Ready Button: " + readyState)));
        readyButton.set(DataComponentTypes.LORE, new LoreComponent(readyLore));
        leadPokemonMenu.setStackInSlot(49, leadPokemonMenu.getRevision(), readyButton);
        ItemStack rivalStatus = new ItemStack((ItemConvertible)(this.rivalReady ? Items.EMERALD : Items.REDSTONE));
        ArrayList<Text> rivalLore = new ArrayList<Text>();
        rivalLore.add(Text.literal((String)(String.valueOf(Formatting.WHITE) + "Opponent: " + String.valueOf(Formatting.AQUA) + this.getRivalProfileName())));
        rivalLore.add(Text.literal((String)(String.valueOf(Formatting.WHITE) + "Selected: " + String.valueOf(Formatting.AQUA) + this.rivalSelectedPokemon + "/" + this.request.format().getTotalPokemonSelected())));
        rivalLore.add(Text.literal((String)(String.valueOf(Formatting.WHITE) + "Ready: " + (this.rivalReady ? String.valueOf(Formatting.GREEN) + "YES" : String.valueOf(Formatting.RED) + "NO"))));
        rivalStatus.set(DataComponentTypes.CUSTOM_NAME, Text.literal((String)(String.valueOf(Formatting.LIGHT_PURPLE) + String.valueOf(Formatting.BOLD) + "Opponent Status")));
        rivalStatus.set(DataComponentTypes.LORE, new LoreComponent(rivalLore));
        leadPokemonMenu.setStackInSlot(4, leadPokemonMenu.getRevision(), rivalStatus);
    }

    private static enum MenuState {
        WAITING_FOR_BOTH,
        WAITING_FOR_RIVAL,
        WAITING_FOR_PLAYER;

    }
}
