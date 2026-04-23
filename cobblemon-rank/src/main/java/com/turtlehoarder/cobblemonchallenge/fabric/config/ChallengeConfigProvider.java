/*
 * Decompiled with CFR 0.152.
 */
package com.turtlehoarder.cobblemonchallenge.fabric.config;

import com.mojang.datafixers.util.Pair;
import com.turtlehoarder.cobblemonchallenge.fabric.config.SimpleConfig;
import java.util.ArrayList;
import java.util.List;

public class ChallengeConfigProvider
implements SimpleConfig.DefaultConfig {
    private String configContents = "";
    private final List<Pair> configsList = new ArrayList<Pair>();

    public void addKeyValuePair(Pair<String, ?> keyValuePair) {
        this.configsList.add(keyValuePair);
        this.configContents = this.configContents + (String)keyValuePair.getFirst() + "=" + String.valueOf(keyValuePair.getSecond()) + "\n";
    }

    @Override
    public String get(String namespace) {
        return this.configContents;
    }
}

