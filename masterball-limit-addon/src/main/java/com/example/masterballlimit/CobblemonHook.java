package com.example.masterballlimit;

import com.cobblemon.mod.common.api.pokeball.PokeBalls;
import com.cobblemon.mod.common.entity.pokeball.EmptyPokeBallEntity;
import com.cobblemon.mod.common.pokeball.PokeBall;

public final class CobblemonHook {
    private CobblemonHook() {
    }

    public static boolean isTrackedBall(EmptyPokeBallEntity entity, Config config) {
        PokeBall usedBall = entity.getPokeBall();
        if (usedBall == PokeBalls.getMasterBall()) {
            return true;
        }

        return config.countAncientOriginBall && usedBall == PokeBalls.getAncientOriginBall();
    }
}
