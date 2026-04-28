package com.turtlehoarder.cobblemonchallenge.common.gui;

import net.minecraft.server.network.ServerPlayerEntity;

public interface LeadPokemonSelectionController {
    boolean teamPreviewOn();

    int getMaxPokemonSelection();

    long getCreationTimeMillis();

    void onPokemonSelected(LeadPokemonMenuProvider menuProvider);

    void onPokemonUnselected(LeadPokemonMenuProvider menuProvider);

    void onReadyStateChanged(LeadPokemonMenuProvider menuProvider);

    void onPlayerCloseMenu(ServerPlayerEntity player);
}
