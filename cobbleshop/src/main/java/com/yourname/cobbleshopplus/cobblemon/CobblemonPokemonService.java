package com.yourname.cobbleshopplus.cobblemon;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;

public final class CobblemonPokemonService {
    private CobblemonPokemonService() {
    }

    public static boolean isCobblemonLoaded() {
        return FabricLoader.getInstance().isModLoaded("cobblemon");
    }

    public static boolean givePokemon(ServerPlayerEntity player, PokemonRewardBuilder.PokemonSpec spec) {
        if (!isCobblemonLoaded() || spec.species().isBlank()) {
            return false;
        }
        String playerName = player.getGameProfile().getName();
        String command = "pokegive " + playerName + " " + spec.commandSpec();
        ServerCommandSource source = player.getServer().getCommandSource().withLevel(4).withSilent();
        try {
            player.getServer().getCommandManager().executeWithPrefix(source, command);
            return true;
        } catch (RuntimeException exception) {
            return false;
        }
    }
}
