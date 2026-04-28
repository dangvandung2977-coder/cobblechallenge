package com.yourname.cobbleshopplus.gui;

import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.server.network.ServerPlayerEntity;

public record GuiClickContext(ServerPlayerEntity player, int slot, int button, SlotActionType actionType) {
    public boolean left() {
        return button == 0 && actionType == SlotActionType.PICKUP;
    }

    public boolean right() {
        return button == 1 && actionType == SlotActionType.PICKUP;
    }

    public boolean shiftLeft() {
        return button == 0 && actionType == SlotActionType.QUICK_MOVE;
    }

    public boolean shiftRight() {
        return button == 1 && actionType == SlotActionType.QUICK_MOVE;
    }
}
