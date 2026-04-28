package com.yourname.cobbleshopplus.events;

import com.yourname.cobbleshopplus.crates.CrateService;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;

public final class PlayerDisconnectHandler {
    private PlayerDisconnectHandler() {
    }

    public static void register() {
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> CrateService.clearRolling(handler.player.getUuid()));
    }
}
