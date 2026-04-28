package com.yourname.cobbleshopplus.gui;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.server.network.ServerPlayerEntity;

public class GuiScreenHandler extends GenericContainerScreenHandler {
    private final GuiMenu menu;

    public GuiScreenHandler(int syncId, PlayerInventory playerInventory, GuiMenu menu) {
        super(typeForRows(menu.rows()), syncId, playerInventory, menu.inventory(), menu.rows());
        this.menu = menu;
        this.menu.attach(this);
    }

    @Override
    public void onSlotClick(int slotIndex, int button, SlotActionType actionType, PlayerEntity player) {
        if (!(player instanceof ServerPlayerEntity serverPlayer)) {
            return;
        }
        if (slotIndex < 0) {
            return;
        }
        int topSize = menu.inventory().size();
        if (slotIndex < topSize) {
            GuiClickContext context = new GuiClickContext(serverPlayer, slotIndex, button, actionType);
            if (menu.handleClick(context)) {
                sendContentUpdates();
                return;
            }
            if (menu.canInteractWithTopSlot(slotIndex)) {
                super.onSlotClick(slotIndex, button, actionType, player);
                return;
            }
            return;
        }
        if (!menu.canClickPlayerInventory()) {
            return;
        }
        super.onSlotClick(slotIndex, button, actionType, player);
    }

    @Override
    public ItemStack quickMove(PlayerEntity player, int slot) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean canUse(PlayerEntity player) {
        return true;
    }

    @Override
    public void onClosed(PlayerEntity player) {
        if (player instanceof ServerPlayerEntity serverPlayer) {
            menu.onClose(serverPlayer);
        }
        super.onClosed(player);
    }

    private static ScreenHandlerType<GenericContainerScreenHandler> typeForRows(int rows) {
        return switch (rows) {
            case 1 -> ScreenHandlerType.GENERIC_9X1;
            case 2 -> ScreenHandlerType.GENERIC_9X2;
            case 3 -> ScreenHandlerType.GENERIC_9X3;
            case 4 -> ScreenHandlerType.GENERIC_9X4;
            case 5 -> ScreenHandlerType.GENERIC_9X5;
            default -> ScreenHandlerType.GENERIC_9X6;
        };
    }
}
