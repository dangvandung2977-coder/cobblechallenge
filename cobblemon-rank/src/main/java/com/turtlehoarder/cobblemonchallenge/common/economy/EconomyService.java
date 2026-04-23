/*
 * Decompiled with CFR 0.152.
 */
package com.turtlehoarder.cobblemonchallenge.common.economy;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;

public interface EconomyService {
    public boolean reward(MinecraftServer var1, ServerPlayerEntity var2, long var3, String var5);
}

