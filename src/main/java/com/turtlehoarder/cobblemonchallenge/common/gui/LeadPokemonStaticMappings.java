/*
 * Decompiled with CFR 0.152.
 */
package com.turtlehoarder.cobblemonchallenge.common.gui;

import com.turtlehoarder.cobblemonchallenge.common.command.ChallengeCommand;
import java.util.Collections;
import java.util.List;
import java.util.Map;

public class LeadPokemonStaticMappings {
    private static final Map<Integer, Integer> allySlotToMenuIDDoubles = Map.of(1, 20, 2, 21);
    private static final Map<Integer, Integer> rivalSlotToMenuIDDoubles = Map.of(1, 23, 2, 24);
    private static final List<Integer> allyGlassLockin2v2 = List.of(Integer.valueOf(11), Integer.valueOf(12), Integer.valueOf(29), Integer.valueOf(30));
    private static final List<Integer> rivalGlassLockin2v2 = List.of(Integer.valueOf(14), Integer.valueOf(15), Integer.valueOf(32), Integer.valueOf(33));
    private static final Map<Integer, Integer> allySlotToMenuID3v3 = Map.of(1, 12, 2, 21, 3, 30);
    private static final Map<Integer, Integer> rivalSlotToMenuID3v3 = Map.of(1, 14, 2, 23, 3, 32);
    private static final List<Integer> allyGlassLockin3v3 = List.of(Integer.valueOf(3), Integer.valueOf(11), Integer.valueOf(20), Integer.valueOf(29), Integer.valueOf(39));
    private static final List<Integer> rivalGlassLockin3v3 = List.of(Integer.valueOf(5), Integer.valueOf(15), Integer.valueOf(24), Integer.valueOf(33), Integer.valueOf(41));
    private static final Map<Integer, Integer> allySlotToMenuID4v4 = Map.of(1, 12, 2, 21, 3, 30, 4, 39);
    private static final Map<Integer, Integer> rivalSlotToMenuID4v4 = Map.of(1, 14, 2, 23, 3, 32, 4, 41);
    private static final List<Integer> allyGlassLockin4v4 = List.of(Integer.valueOf(48), Integer.valueOf(38), Integer.valueOf(29), Integer.valueOf(20), Integer.valueOf(11), Integer.valueOf(3));
    private static final List<Integer> rivalGlassLockin4v4 = List.of(Integer.valueOf(5), Integer.valueOf(15), Integer.valueOf(24), Integer.valueOf(33), Integer.valueOf(42), Integer.valueOf(50));
    private static final Map<Integer, Integer> allySlotToMenuID5v5 = Map.of(1, 12, 2, 21, 3, 30, 4, 39, 5, 48);
    private static final Map<Integer, Integer> rivalSlotToMenuID5v5 = Map.of(1, 14, 2, 23, 3, 32, 4, 41, 5, 50);
    private static final List<Integer> allyGlassLockin5v5 = List.of(Integer.valueOf(2), Integer.valueOf(3), Integer.valueOf(11), Integer.valueOf(20), Integer.valueOf(29), Integer.valueOf(38), Integer.valueOf(47));
    private static final List<Integer> rivalGlassLockin5v5 = List.of(Integer.valueOf(5), Integer.valueOf(6), Integer.valueOf(15), Integer.valueOf(24), Integer.valueOf(33), Integer.valueOf(42), Integer.valueOf(51));
    private static final Map<Integer, Integer> allySlotToMenuID6v6 = Map.of(1, 2, 2, 11, 3, 20, 4, 29, 5, 38, 6, 47);
    private static final Map<Integer, Integer> rivalSlotToMenuID6v6 = Map.of(1, 6, 2, 15, 3, 24, 4, 33, 5, 42, 6, 51);
    private static final List<Integer> allyGlassLockin6v6 = List.of(Integer.valueOf(1), Integer.valueOf(2), Integer.valueOf(3), Integer.valueOf(11), Integer.valueOf(20), Integer.valueOf(29), Integer.valueOf(38), Integer.valueOf(47));
    private static final List<Integer> rivalGlassLockin6v6 = List.of(Integer.valueOf(5), Integer.valueOf(6), Integer.valueOf(7), Integer.valueOf(15), Integer.valueOf(24), Integer.valueOf(33), Integer.valueOf(42), Integer.valueOf(51));

    protected static List<Integer> getLockinGlassPositionAlly(ChallengeCommand.ChallengeRequest request) {
        return switch (request.format().getTotalPokemonSelected()) {
            case 6 -> allyGlassLockin6v6;
            case 5 -> allyGlassLockin5v5;
            case 4 -> allyGlassLockin4v4;
            case 3 -> allyGlassLockin3v3;
            case 2 -> allyGlassLockin2v2;
            default -> Collections.emptyList();
        };
    }

    protected static List<Integer> getLockinGlassPositionRival(ChallengeCommand.ChallengeRequest request) {
        return switch (request.format().getTotalPokemonSelected()) {
            case 6 -> rivalGlassLockin6v6;
            case 5 -> rivalGlassLockin5v5;
            case 4 -> rivalGlassLockin4v4;
            case 3 -> rivalGlassLockin3v3;
            case 2 -> rivalGlassLockin2v2;
            default -> Collections.emptyList();
        };
    }

    protected static Map<Integer, Integer> getPositionAllyMap(ChallengeCommand.ChallengeRequest request) {
        return switch (request.format().getTotalPokemonSelected()) {
            case 6 -> allySlotToMenuID6v6;
            case 5 -> allySlotToMenuID5v5;
            case 4 -> allySlotToMenuID4v4;
            case 3 -> allySlotToMenuID3v3;
            case 2 -> allySlotToMenuIDDoubles;
            default -> Collections.emptyMap();
        };
    }

    protected static Map<Integer, Integer> getPositionRivalMap(ChallengeCommand.ChallengeRequest request) {
        return switch (request.format().getTotalPokemonSelected()) {
            case 6 -> rivalSlotToMenuID6v6;
            case 5 -> rivalSlotToMenuID5v5;
            case 4 -> rivalSlotToMenuID4v4;
            case 3 -> rivalSlotToMenuID3v3;
            case 2 -> rivalSlotToMenuIDDoubles;
            default -> Collections.emptyMap();
        };
    }
}

