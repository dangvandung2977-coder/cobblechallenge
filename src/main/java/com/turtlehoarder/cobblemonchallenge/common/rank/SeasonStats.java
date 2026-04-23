/*
 * Decompiled with CFR 0.152.
 */
package com.turtlehoarder.cobblemonchallenge.common.rank;

public class SeasonStats {
    private int rankedWins;
    private int rankedLosses;
    private int rankedPlayed;
    private int eloGain;
    private int eloLoss;

    public void onWin(int eloDelta) {
        ++this.rankedWins;
        ++this.rankedPlayed;
        if (eloDelta > 0) {
            this.eloGain += eloDelta;
        }
    }

    public void onLoss(int eloDelta) {
        ++this.rankedLosses;
        ++this.rankedPlayed;
        if (eloDelta < 0) {
            this.eloLoss += Math.abs(eloDelta);
        }
    }

    public int getRankedWins() {
        return this.rankedWins;
    }

    public int getRankedLosses() {
        return this.rankedLosses;
    }

    public int getRankedPlayed() {
        return this.rankedPlayed;
    }

    public int getEloGain() {
        return this.eloGain;
    }

    public int getEloLoss() {
        return this.eloLoss;
    }
}

