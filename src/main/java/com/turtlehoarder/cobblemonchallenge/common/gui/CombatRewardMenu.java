/*
 * Decompiled with CFR 0.152.
 */
package com.turtlehoarder.cobblemonchallenge.common.gui;

import com.turtlehoarder.cobblemonchallenge.common.gui.CombatRewardMenuProvider;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.screen.slot.SlotActionType;
import org.jetbrains.annotations.NotNull;

public class CombatRewardMenu
extends GenericContainerScreenHandler {
    private final CombatRewardMenuProvider provider;

    public CombatRewardMenu(CombatRewardMenuProvider provider, int containerId, PlayerInventory inventory) {
        super(ScreenHandlerType.GENERIC_9X4, containerId, inventory, (Inventory)new SimpleInventory(36), 4);
        this.provider = provider;
    }

    public void onSlotClick(int slotIndex, int button, SlotActionType actionType, PlayerEntity player) {
        this.provider.onMenuClick(this, slotIndex, button, actionType, player);
    }

    public boolean canUse(@NotNull PlayerEntity player) {
        return true;
    }
}

