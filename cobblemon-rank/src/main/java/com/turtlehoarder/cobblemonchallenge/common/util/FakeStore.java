/*
 * Decompiled with CFR 0.152.
 */
package com.turtlehoarder.cobblemonchallenge.common.util;

import com.cobblemon.mod.common.api.storage.party.PlayerPartyStore;
import com.cobblemon.mod.common.pokemon.Pokemon;
import java.util.UUID;
import org.jetbrains.annotations.NotNull;

public class FakeStore
extends PlayerPartyStore {
    public FakeStore(@NotNull UUID uuid) {
        super(uuid, uuid);
    }

    public boolean add(Pokemon p) {
        return true;
    }
}

