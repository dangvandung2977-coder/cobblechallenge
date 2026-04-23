/*
 * Decompiled with CFR 0.152.
 */
package com.turtlehoarder.cobblemonchallenge.common.gui;

import com.turtlehoarder.cobblemonchallenge.common.gui.LeadPokemonMenuProvider;
import java.util.List;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.screen.slot.SlotActionType;
import org.jetbrains.annotations.NotNull;

public class LeadPokemonMenu
extends GenericContainerScreenHandler {
    private LeadPokemonMenuProvider menuProvider;
    private boolean isValid = true;

    public LeadPokemonMenu(LeadPokemonMenuProvider menuProvider, int pContainerId, PlayerInventory pPlayerInventory) {
        super(ScreenHandlerType.GENERIC_9X6, pContainerId, pPlayerInventory, (Inventory)new SimpleInventory(54), 6);
        this.menuProvider = menuProvider;
    }

    public void onClosed(PlayerEntity player) {
        super.onClosed(player);
        this.menuProvider.onPlayerCloseContainer();
    }

    public void setItemSlotMulti(ItemStack item, Integer ... slots) {
        Integer[] integerArray = slots;
        int n = integerArray.length;
        for (int i = 0; i < n; ++i) {
            int slot = integerArray[i];
            super.setStackInSlot(slot, this.getRevision(), item);
        }
    }

    public void setItemSlotMulti(ItemStack item, List<Integer> slots) {
        for (int slot : slots) {
            super.setStackInSlot(slot, this.getRevision(), item);
        }
    }

    public void invalidateMenu() {
        this.isValid = false;
    }

    public boolean canUse(@NotNull PlayerEntity player) {
        return super.canUse(player) && this.isValid;
    }

    public void onSlotClick(int slotIndex, int button, SlotActionType actionType, PlayerEntity player) {
        if (this.isValid(slotIndex) && slotIndex != -999) {
            if (slotIndex % 9 == 0) {
                this.menuProvider.onSelectPokemonSlot(this, slotIndex / 9);
            } else {
                this.menuProvider.onGeneralMenuClick(this, slotIndex);
            }
        }
    }
}

