package com.runeglass.runelite;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

final class DiaryCatalog
{
    static final int VERSION = 1;
    static final List<Tier> TIERS = Collections.unmodifiableList(Arrays.asList(
        new Tier("ardougne_easy", 6291, new Task[] {
            new Task("ardougne_easy_01", new Rule(true, 1196, 0)),
            new Task("ardougne_easy_02", new Rule(true, 1196, 1)),
            new Task("ardougne_easy_03", new Rule(true, 1196, 2)),
            new Task("ardougne_easy_04", new Rule(true, 1196, 4)),
            new Task("ardougne_easy_05", new Rule(true, 1196, 5)),
            new Task("ardougne_easy_06", new Rule(true, 1196, 6)),
            new Task("ardougne_easy_07", new Rule(true, 1196, 7)),
            new Task("ardougne_easy_08", new Rule(true, 1196, 9)),
            new Task("ardougne_easy_09", new Rule(true, 1196, 11)),
            new Task("ardougne_easy_10", new Rule(true, 1196, 12))
        }),
        new Tier("ardougne_medium", 6292, new Task[] {
            new Task("ardougne_medium_01", new Rule(true, 1196, 13)),
            new Task("ardougne_medium_02", new Rule(true, 1196, 14)),
            new Task("ardougne_medium_03", new Rule(true, 1196, 15)),
            new Task("ardougne_medium_04", new Rule(true, 1196, 16)),
            new Task("ardougne_medium_05", new Rule(true, 1196, 17)),
            new Task("ardougne_medium_06", new Rule(true, 1196, 18)),
            new Task("ardougne_medium_07", new Rule(true, 1196, 19)),
            new Task("ardougne_medium_08", new Rule(true, 1196, 20)),
            new Task("ardougne_medium_09", new Rule(true, 1196, 21)),
            new Task("ardougne_medium_10", new Rule(true, 1196, 23)),
            new Task("ardougne_medium_11", new Rule(true, 1196, 24)),
            new Task("ardougne_medium_12", new Rule(true, 1196, 25))
        }),
        new Tier("ardougne_hard", 6293, new Task[] {
            new Task("ardougne_hard_01", new Rule(true, 1196, 26)),
            new Task("ardougne_hard_02", new Rule(true, 1196, 27)),
            new Task("ardougne_hard_03", new Rule(true, 1196, 28)),
            new Task("ardougne_hard_04", new Rule(true, 1196, 29)),
            new Task("ardougne_hard_05", new Rule(true, 1196, 30)),
            new Task("ardougne_hard_06", new Rule(true, 1196, 31)),
            new Task("ardougne_hard_07", new Rule(true, 1197, 0)),
            new Task("ardougne_hard_08", new Rule(true, 1197, 1)),
            new Task("ardougne_hard_09", new Rule(true, 1197, 2)),
            new Task("ardougne_hard_10", new Rule(true, 1197, 3)),
            new Task("ardougne_hard_11", new Rule(true, 1197, 4)),
            new Task("ardougne_hard_12", new Rule(true, 1197, 5))
        }),
        new Tier("ardougne_elite", 6294, new Task[] {
            new Task("ardougne_elite_01", new Rule(true, 1197, 6)),
            new Task("ardougne_elite_02", new Rule(true, 1197, 7)),
            new Task("ardougne_elite_03", new Rule(true, 1197, 9)),
            new Task("ardougne_elite_04", new Rule(true, 1197, 8)),
            new Task("ardougne_elite_05", new Rule(true, 1197, 10)),
            new Task("ardougne_elite_06", new Rule(true, 1197, 11)),
            new Task("ardougne_elite_07", new Rule(true, 1197, 12)),
            new Task("ardougne_elite_08", new Rule(true, 1197, 13))
        }),
        new Tier("desert_easy", 6295, new Task[] {
            new Task("desert_easy_01", new Rule(true, 1198, 1)),
            new Task("desert_easy_02", new Rule(true, 1198, 2)),
            new Task("desert_easy_03", new Rule(true, 1198, 3)),
            new Task("desert_easy_04", new Rule(true, 1198, 4)),
            new Task("desert_easy_05", new Rule(true, 1198, 5)),
            new Task("desert_easy_06", new Rule(true, 1198, 6)),
            new Task("desert_easy_07", new Rule(true, 1198, 7)),
            new Task("desert_easy_08", new Rule(true, 1198, 8)),
            new Task("desert_easy_09", new Rule(true, 1198, 9)),
            new Task("desert_easy_10", new Rule(true, 1198, 10)),
            new Task("desert_easy_11", new Rule(true, 1198, 11))
        }),
        new Tier("desert_medium", 6296, new Task[] {
            new Task("desert_medium_01", new Rule(true, 1198, 12)),
            new Task("desert_medium_02", new Rule(true, 1198, 13)),
            new Task("desert_medium_03", new Rule(true, 1198, 14)),
            new Task("desert_medium_04", new Rule(true, 1198, 15)),
            new Task("desert_medium_05", new Rule(true, 1198, 16)),
            new Task("desert_medium_06", new Rule(true, 1198, 17)),
            new Task("desert_medium_07", new Rule(true, 1198, 18)),
            new Task("desert_medium_08", new Rule(true, 1198, 19)),
            new Task("desert_medium_09", new Rule(true, 1198, 20)),
            new Task("desert_medium_10", new Rule(true, 1198, 21)),
            new Task("desert_medium_11", new Rule(true, 1198, 22), new Rule(true, 1199, 9)),
            new Task("desert_medium_12", new Rule(true, 1198, 23))
        }),
        new Tier("desert_hard", 6297, new Task[] {
            new Task("desert_hard_01", new Rule(true, 1198, 24)),
            new Task("desert_hard_02", new Rule(true, 1198, 25)),
            new Task("desert_hard_03", new Rule(true, 1198, 26)),
            new Task("desert_hard_04", new Rule(true, 1198, 27)),
            new Task("desert_hard_05", new Rule(true, 1198, 28)),
            new Task("desert_hard_06", new Rule(true, 1198, 29)),
            new Task("desert_hard_07", new Rule(true, 1198, 30)),
            new Task("desert_hard_08", new Rule(true, 1198, 31)),
            new Task("desert_hard_09", new Rule(true, 1199, 0)),
            new Task("desert_hard_10", new Rule(true, 1199, 1))
        }),
        new Tier("desert_elite", 6298, new Task[] {
            new Task("desert_elite_01", new Rule(true, 1199, 2)),
            new Task("desert_elite_02", new Rule(true, 1199, 4)),
            new Task("desert_elite_03", new Rule(true, 1199, 5)),
            new Task("desert_elite_04", new Rule(true, 1199, 6)),
            new Task("desert_elite_05", new Rule(true, 1199, 7)),
            new Task("desert_elite_06", new Rule(true, 1199, 8))
        }),
        new Tier("falador_easy", 6299, new Task[] {
            new Task("falador_easy_01", new Rule(true, 1186, 0)),
            new Task("falador_easy_02", new Rule(true, 1186, 1)),
            new Task("falador_easy_03", new Rule(true, 1186, 2)),
            new Task("falador_easy_04", new Rule(true, 1186, 3)),
            new Task("falador_easy_05", new Rule(true, 1186, 4)),
            new Task("falador_easy_06", new Rule(true, 1186, 5)),
            new Task("falador_easy_07", new Rule(true, 1186, 6)),
            new Task("falador_easy_08", new Rule(true, 1186, 7)),
            new Task("falador_easy_09", new Rule(true, 1186, 8)),
            new Task("falador_easy_10", new Rule(true, 1186, 9)),
            new Task("falador_easy_11", new Rule(true, 1186, 10))
        }),
        new Tier("falador_medium", 6300, new Task[] {
            new Task("falador_medium_01", new Rule(true, 1186, 11)),
            new Task("falador_medium_02", new Rule(true, 1186, 12)),
            new Task("falador_medium_03", new Rule(true, 1186, 13)),
            new Task("falador_medium_04", new Rule(true, 1186, 14)),
            new Task("falador_medium_05", new Rule(true, 1186, 15)),
            new Task("falador_medium_06", new Rule(true, 1186, 16)),
            new Task("falador_medium_07", new Rule(true, 1186, 17)),
            new Task("falador_medium_08", new Rule(true, 1186, 18)),
            new Task("falador_medium_09", new Rule(true, 1186, 20)),
            new Task("falador_medium_10", new Rule(true, 1186, 21)),
            new Task("falador_medium_11", new Rule(true, 1186, 22)),
            new Task("falador_medium_12", new Rule(true, 1186, 23)),
            new Task("falador_medium_13", new Rule(true, 1186, 24)),
            new Task("falador_medium_14", new Rule(true, 1186, 25))
        }),
        new Tier("falador_hard", 6301, new Task[] {
            new Task("falador_hard_01", new Rule(true, 1186, 26)),
            new Task("falador_hard_02", new Rule(true, 1186, 27)),
            new Task("falador_hard_03", new Rule(true, 1186, 28)),
            new Task("falador_hard_04", new Rule(true, 1186, 29)),
            new Task("falador_hard_05", new Rule(true, 1186, 30)),
            new Task("falador_hard_06", new Rule(true, 1186, 31)),
            new Task("falador_hard_07", new Rule(true, 1187, 0)),
            new Task("falador_hard_08", new Rule(true, 1187, 1)),
            new Task("falador_hard_09", new Rule(true, 1187, 2)),
            new Task("falador_hard_10", new Rule(true, 1187, 3)),
            new Task("falador_hard_11", new Rule(true, 1187, 4))
        }),
        new Tier("falador_elite", 6302, new Task[] {
            new Task("falador_elite_01", new Rule(true, 1187, 5)),
            new Task("falador_elite_02", new Rule(true, 1187, 6)),
            new Task("falador_elite_03", new Rule(true, 1187, 7)),
            new Task("falador_elite_04", new Rule(true, 1187, 8)),
            new Task("falador_elite_05", new Rule(true, 1187, 9)),
            new Task("falador_elite_06", new Rule(true, 1187, 10))
        }),
        new Tier("fremennik_easy", 6303, new Task[] {
            new Task("fremennik_easy_01", new Rule(true, 1184, 1)),
            new Task("fremennik_easy_02", new Rule(true, 1184, 2)),
            new Task("fremennik_easy_03", new Rule(true, 1184, 3)),
            new Task("fremennik_easy_04", new Rule(true, 1184, 4)),
            new Task("fremennik_easy_05", new Rule(true, 1184, 5)),
            new Task("fremennik_easy_06", new Rule(true, 1184, 6)),
            new Task("fremennik_easy_07", new Rule(true, 1184, 7)),
            new Task("fremennik_easy_08", new Rule(true, 1184, 8)),
            new Task("fremennik_easy_09", new Rule(true, 1184, 9)),
            new Task("fremennik_easy_10", new Rule(true, 1184, 10))
        }),
        new Tier("fremennik_medium", 6304, new Task[] {
            new Task("fremennik_medium_01", new Rule(true, 1184, 11)),
            new Task("fremennik_medium_02", new Rule(true, 1184, 12)),
            new Task("fremennik_medium_03", new Rule(true, 1184, 13)),
            new Task("fremennik_medium_04", new Rule(true, 1184, 14)),
            new Task("fremennik_medium_05", new Rule(true, 1184, 15)),
            new Task("fremennik_medium_06", new Rule(true, 1184, 17)),
            new Task("fremennik_medium_07", new Rule(true, 1184, 18)),
            new Task("fremennik_medium_08", new Rule(true, 1184, 19)),
            new Task("fremennik_medium_09", new Rule(true, 1184, 20))
        }),
        new Tier("fremennik_hard", 6305, new Task[] {
            new Task("fremennik_hard_01", new Rule(true, 1184, 21)),
            new Task("fremennik_hard_02", new Rule(true, 1184, 23)),
            new Task("fremennik_hard_03", new Rule(true, 1184, 24)),
            new Task("fremennik_hard_04", new Rule(true, 1184, 25)),
            new Task("fremennik_hard_05", new Rule(true, 1184, 26)),
            new Task("fremennik_hard_06", new Rule(true, 1184, 27)),
            new Task("fremennik_hard_07", new Rule(true, 1184, 28)),
            new Task("fremennik_hard_08", new Rule(true, 1184, 29)),
            new Task("fremennik_hard_09", new Rule(true, 1184, 30))
        }),
        new Tier("fremennik_elite", 6306, new Task[] {
            new Task("fremennik_elite_01", new Rule(true, 1184, 31)),
            new Task("fremennik_elite_02", new Rule(true, 1185, 0)),
            new Task("fremennik_elite_03", new Rule(true, 1185, 1)),
            new Task("fremennik_elite_04", new Rule(true, 1185, 2)),
            new Task("fremennik_elite_05", new Rule(true, 1185, 3)),
            new Task("fremennik_elite_06", new Rule(true, 1185, 4))
        }),
        new Tier("kandarin_easy", 6307, new Task[] {
            new Task("kandarin_easy_01", new Rule(true, 1178, 1)),
            new Task("kandarin_easy_02", new Rule(true, 1178, 2)),
            new Task("kandarin_easy_03", new Rule(true, 1178, 3)),
            new Task("kandarin_easy_04", new Rule(true, 1178, 4)),
            new Task("kandarin_easy_05", new Rule(true, 1178, 5)),
            new Task("kandarin_easy_06", new Rule(true, 1178, 6)),
            new Task("kandarin_easy_07", new Rule(true, 1178, 7)),
            new Task("kandarin_easy_08", new Rule(true, 1178, 8)),
            new Task("kandarin_easy_09", new Rule(true, 1178, 9)),
            new Task("kandarin_easy_10", new Rule(true, 1178, 10)),
            new Task("kandarin_easy_11", new Rule(true, 1178, 11))
        }),
        new Tier("kandarin_medium", 6308, new Task[] {
            new Task("kandarin_medium_01", new Rule(true, 1178, 12)),
            new Task("kandarin_medium_02", new Rule(true, 1178, 13)),
            new Task("kandarin_medium_03", new Rule(true, 1178, 14)),
            new Task("kandarin_medium_04", new Rule(true, 1178, 15)),
            new Task("kandarin_medium_05", new Rule(true, 1178, 16)),
            new Task("kandarin_medium_06", new Rule(true, 1178, 17)),
            new Task("kandarin_medium_07", new Rule(true, 1178, 18)),
            new Task("kandarin_medium_08", new Rule(true, 1178, 19)),
            new Task("kandarin_medium_09", new Rule(true, 1178, 20)),
            new Task("kandarin_medium_10", new Rule(true, 1178, 21)),
            new Task("kandarin_medium_11", new Rule(true, 1178, 22)),
            new Task("kandarin_medium_12", new Rule(true, 1178, 23)),
            new Task("kandarin_medium_13", new Rule(true, 1178, 24)),
            new Task("kandarin_medium_14", new Rule(true, 1178, 25))
        }),
        new Tier("kandarin_hard", 6309, new Task[] {
            new Task("kandarin_hard_01", new Rule(true, 1178, 26)),
            new Task("kandarin_hard_02", new Rule(true, 1178, 27)),
            new Task("kandarin_hard_03", new Rule(true, 1178, 28)),
            new Task("kandarin_hard_04", new Rule(true, 1178, 29)),
            new Task("kandarin_hard_05", new Rule(true, 1178, 30)),
            new Task("kandarin_hard_06", new Rule(true, 1178, 31)),
            new Task("kandarin_hard_07", new Rule(true, 1179, 0)),
            new Task("kandarin_hard_08", new Rule(true, 1179, 1)),
            new Task("kandarin_hard_09", new Rule(true, 1179, 2)),
            new Task("kandarin_hard_10", new Rule(true, 1179, 3)),
            new Task("kandarin_hard_11", new Rule(true, 1179, 4))
        }),
        new Tier("kandarin_elite", 6310, new Task[] {
            new Task("kandarin_elite_01", new Rule(true, 1179, 5)),
            new Task("kandarin_elite_02", new Rule(true, 1179, 6)),
            new Task("kandarin_elite_03", new Rule(true, 1179, 7)),
            new Task("kandarin_elite_04", new Rule(true, 1179, 8)),
            new Task("kandarin_elite_05", new Rule(true, 1179, 9)),
            new Task("kandarin_elite_06", new Rule(true, 1179, 10)),
            new Task("kandarin_elite_07", new Rule(true, 1179, 11))
        }),
        new Tier("karamja_easy", 2423, new Task[] {
            new Task("karamja_easy_01", new Rule(false, 3566, 5)),
            new Task("karamja_easy_02", new Rule(false, 3567, 1)),
            new Task("karamja_easy_03", new Rule(false, 3568, 1)),
            new Task("karamja_easy_04", new Rule(false, 3569, 1)),
            new Task("karamja_easy_05", new Rule(false, 3570, 1)),
            new Task("karamja_easy_06", new Rule(false, 3571, 1)),
            new Task("karamja_easy_07", new Rule(false, 3572, 1)),
            new Task("karamja_easy_08", new Rule(false, 3573, 5)),
            new Task("karamja_easy_09", new Rule(false, 3574, 1)),
            new Task("karamja_easy_10", new Rule(false, 3575, 1))
        }),
        new Tier("karamja_medium", 6288, new Task[] {
            new Task("karamja_medium_01", new Rule(false, 3579, 1)),
            new Task("karamja_medium_02", new Rule(false, 3580, 1)),
            new Task("karamja_medium_03", new Rule(false, 3581, 1)),
            new Task("karamja_medium_04", new Rule(false, 3582, 1)),
            new Task("karamja_medium_05", new Rule(false, 3583, 1)),
            new Task("karamja_medium_06", new Rule(false, 3584, 1)),
            new Task("karamja_medium_07", new Rule(false, 3596, 1)),
            new Task("karamja_medium_08", new Rule(false, 3586, 1)),
            new Task("karamja_medium_09", new Rule(false, 3587, 1)),
            new Task("karamja_medium_10", new Rule(false, 3588, 1)),
            new Task("karamja_medium_11", new Rule(false, 3589, 1)),
            new Task("karamja_medium_12", new Rule(false, 3590, 1)),
            new Task("karamja_medium_13", new Rule(false, 3591, 1)),
            new Task("karamja_medium_14", new Rule(false, 3592, 1)),
            new Task("karamja_medium_15", new Rule(false, 3593, 1)),
            new Task("karamja_medium_16", new Rule(false, 3594, 1)),
            new Task("karamja_medium_17", new Rule(false, 3595, 1)),
            new Task("karamja_medium_18", new Rule(false, 3597, 1)),
            new Task("karamja_medium_19", new Rule(false, 3585, 1))
        }),
        new Tier("karamja_hard", 6289, new Task[] {
            new Task("karamja_hard_01", new Rule(false, 3600, 1)),
            new Task("karamja_hard_02", new Rule(false, 3601, 1)),
            new Task("karamja_hard_03", new Rule(false, 3602, 1)),
            new Task("karamja_hard_04", new Rule(false, 3603, 1)),
            new Task("karamja_hard_05", new Rule(false, 3604, 1)),
            new Task("karamja_hard_06", new Rule(false, 3605, 1)),
            new Task("karamja_hard_07", new Rule(false, 3606, 1)),
            new Task("karamja_hard_08", new Rule(false, 3607, 5)),
            new Task("karamja_hard_09", new Rule(false, 3608, 1)),
            new Task("karamja_hard_10", new Rule(false, 3609, 1))
        }),
        new Tier("karamja_elite", 6290, new Task[] {
            new Task("karamja_elite_01", new Rule(true, 1200, 1)),
            new Task("karamja_elite_02", new Rule(true, 1200, 2)),
            new Task("karamja_elite_03", new Rule(true, 1200, 3)),
            new Task("karamja_elite_04", new Rule(true, 1200, 4)),
            new Task("karamja_elite_05", new Rule(true, 1200, 5))
        }),
        new Tier("kourend-kebos_easy", 7933, new Task[] {
            new Task("kourend-kebos_easy_01", new Rule(true, 2085, 1)),
            new Task("kourend-kebos_easy_02", new Rule(true, 2085, 2)),
            new Task("kourend-kebos_easy_03", new Rule(true, 2085, 3)),
            new Task("kourend-kebos_easy_04", new Rule(true, 2085, 4)),
            new Task("kourend-kebos_easy_05", new Rule(true, 2085, 5)),
            new Task("kourend-kebos_easy_06", new Rule(true, 2085, 6)),
            new Task("kourend-kebos_easy_07", new Rule(true, 2085, 7)),
            new Task("kourend-kebos_easy_08", new Rule(true, 2085, 8)),
            new Task("kourend-kebos_easy_09", new Rule(true, 2085, 9)),
            new Task("kourend-kebos_easy_10", new Rule(true, 2085, 10)),
            new Task("kourend-kebos_easy_11", new Rule(true, 2085, 11)),
            new Task("kourend-kebos_easy_12", new Rule(true, 2085, 12))
        }),
        new Tier("kourend-kebos_medium", 7934, new Task[] {
            new Task("kourend-kebos_medium_01", new Rule(true, 2085, 25)),
            new Task("kourend-kebos_medium_02", new Rule(true, 2085, 13)),
            new Task("kourend-kebos_medium_03", new Rule(true, 2085, 14)),
            new Task("kourend-kebos_medium_04", new Rule(true, 2085, 15)),
            new Task("kourend-kebos_medium_05", new Rule(true, 2085, 21)),
            new Task("kourend-kebos_medium_06", new Rule(true, 2085, 16)),
            new Task("kourend-kebos_medium_07", new Rule(true, 2085, 17)),
            new Task("kourend-kebos_medium_08", new Rule(true, 2085, 18)),
            new Task("kourend-kebos_medium_09", new Rule(true, 2085, 19)),
            new Task("kourend-kebos_medium_10", new Rule(true, 2085, 22)),
            new Task("kourend-kebos_medium_11", new Rule(true, 2085, 20)),
            new Task("kourend-kebos_medium_12", new Rule(true, 2085, 23)),
            new Task("kourend-kebos_medium_13", new Rule(true, 2085, 24))
        }),
        new Tier("kourend-kebos_hard", 7935, new Task[] {
            new Task("kourend-kebos_hard_01", new Rule(true, 2085, 26)),
            new Task("kourend-kebos_hard_02", new Rule(true, 2085, 27)),
            new Task("kourend-kebos_hard_03", new Rule(true, 2085, 28)),
            new Task("kourend-kebos_hard_04", new Rule(true, 2085, 29)),
            new Task("kourend-kebos_hard_05", new Rule(true, 2085, 31)),
            new Task("kourend-kebos_hard_06", new Rule(true, 2085, 30)),
            new Task("kourend-kebos_hard_07", new Rule(true, 2086, 0)),
            new Task("kourend-kebos_hard_08", new Rule(true, 2086, 1)),
            new Task("kourend-kebos_hard_09", new Rule(true, 2086, 2)),
            new Task("kourend-kebos_hard_10", new Rule(true, 2086, 3))
        }),
        new Tier("kourend-kebos_elite", 7936, new Task[] {
            new Task("kourend-kebos_elite_01", new Rule(true, 2086, 4)),
            new Task("kourend-kebos_elite_02", new Rule(true, 2086, 5)),
            new Task("kourend-kebos_elite_03", new Rule(true, 2086, 6)),
            new Task("kourend-kebos_elite_04", new Rule(true, 2086, 7)),
            new Task("kourend-kebos_elite_05", new Rule(true, 2086, 8)),
            new Task("kourend-kebos_elite_06", new Rule(true, 2086, 9)),
            new Task("kourend-kebos_elite_07", new Rule(true, 2086, 10)),
            new Task("kourend-kebos_elite_08", new Rule(true, 2086, 11))
        }),
        new Tier("lumbridge-draynor_easy", 6311, new Task[] {
            new Task("lumbridge-draynor_easy_01", new Rule(true, 1194, 1)),
            new Task("lumbridge-draynor_easy_02", new Rule(true, 1194, 2)),
            new Task("lumbridge-draynor_easy_03", new Rule(true, 1194, 3)),
            new Task("lumbridge-draynor_easy_04", new Rule(true, 1194, 4)),
            new Task("lumbridge-draynor_easy_05", new Rule(true, 1194, 5)),
            new Task("lumbridge-draynor_easy_06", new Rule(true, 1194, 6)),
            new Task("lumbridge-draynor_easy_07", new Rule(true, 1194, 7)),
            new Task("lumbridge-draynor_easy_08", new Rule(true, 1194, 8)),
            new Task("lumbridge-draynor_easy_09", new Rule(true, 1194, 9)),
            new Task("lumbridge-draynor_easy_10", new Rule(true, 1194, 10)),
            new Task("lumbridge-draynor_easy_11", new Rule(true, 1194, 11)),
            new Task("lumbridge-draynor_easy_12", new Rule(true, 1194, 12))
        }),
        new Tier("lumbridge-draynor_medium", 6312, new Task[] {
            new Task("lumbridge-draynor_medium_01", new Rule(true, 1194, 13)),
            new Task("lumbridge-draynor_medium_02", new Rule(true, 1194, 14)),
            new Task("lumbridge-draynor_medium_03", new Rule(true, 1194, 15)),
            new Task("lumbridge-draynor_medium_04", new Rule(true, 1194, 16)),
            new Task("lumbridge-draynor_medium_05", new Rule(true, 1194, 17)),
            new Task("lumbridge-draynor_medium_06", new Rule(true, 1194, 18)),
            new Task("lumbridge-draynor_medium_07", new Rule(true, 1194, 19)),
            new Task("lumbridge-draynor_medium_08", new Rule(true, 1194, 20)),
            new Task("lumbridge-draynor_medium_09", new Rule(true, 1194, 21)),
            new Task("lumbridge-draynor_medium_10", new Rule(true, 1194, 22)),
            new Task("lumbridge-draynor_medium_11", new Rule(true, 1194, 23)),
            new Task("lumbridge-draynor_medium_12", new Rule(true, 1194, 24))
        }),
        new Tier("lumbridge-draynor_hard", 6313, new Task[] {
            new Task("lumbridge-draynor_hard_01", new Rule(true, 1194, 25)),
            new Task("lumbridge-draynor_hard_02", new Rule(true, 1194, 26)),
            new Task("lumbridge-draynor_hard_03", new Rule(true, 1194, 27)),
            new Task("lumbridge-draynor_hard_04", new Rule(true, 1194, 28)),
            new Task("lumbridge-draynor_hard_05", new Rule(true, 1194, 29)),
            new Task("lumbridge-draynor_hard_06", new Rule(true, 1194, 30)),
            new Task("lumbridge-draynor_hard_07", new Rule(true, 1194, 31)),
            new Task("lumbridge-draynor_hard_08", new Rule(true, 1195, 0)),
            new Task("lumbridge-draynor_hard_09", new Rule(true, 1195, 1)),
            new Task("lumbridge-draynor_hard_10", new Rule(true, 1195, 2)),
            new Task("lumbridge-draynor_hard_11", new Rule(true, 1195, 3))
        }),
        new Tier("lumbridge-draynor_elite", 6314, new Task[] {
            new Task("lumbridge-draynor_elite_01", new Rule(true, 1195, 4)),
            new Task("lumbridge-draynor_elite_02", new Rule(true, 1195, 5)),
            new Task("lumbridge-draynor_elite_03", new Rule(true, 1195, 6)),
            new Task("lumbridge-draynor_elite_04", new Rule(true, 1195, 7)),
            new Task("lumbridge-draynor_elite_05", new Rule(true, 1195, 8)),
            new Task("lumbridge-draynor_elite_06", new Rule(true, 1195, 9))
        }),
        new Tier("morytania_easy", 6315, new Task[] {
            new Task("morytania_easy_01", new Rule(true, 1180, 1)),
            new Task("morytania_easy_02", new Rule(true, 1180, 2)),
            new Task("morytania_easy_03", new Rule(true, 1180, 3)),
            new Task("morytania_easy_04", new Rule(true, 1180, 4)),
            new Task("morytania_easy_05", new Rule(true, 1180, 5)),
            new Task("morytania_easy_06", new Rule(true, 1180, 6)),
            new Task("morytania_easy_07", new Rule(true, 1180, 7)),
            new Task("morytania_easy_08", new Rule(true, 1180, 8)),
            new Task("morytania_easy_09", new Rule(true, 1180, 9)),
            new Task("morytania_easy_10", new Rule(true, 1180, 10)),
            new Task("morytania_easy_11", new Rule(true, 1180, 11))
        }),
        new Tier("morytania_medium", 6316, new Task[] {
            new Task("morytania_medium_01", new Rule(true, 1180, 12)),
            new Task("morytania_medium_02", new Rule(true, 1180, 13)),
            new Task("morytania_medium_03", new Rule(true, 1180, 14)),
            new Task("morytania_medium_04", new Rule(true, 1180, 15)),
            new Task("morytania_medium_05", new Rule(true, 1180, 16)),
            new Task("morytania_medium_06", new Rule(true, 1180, 17)),
            new Task("morytania_medium_07", new Rule(true, 1180, 18)),
            new Task("morytania_medium_08", new Rule(true, 1180, 19)),
            new Task("morytania_medium_09", new Rule(true, 1180, 20)),
            new Task("morytania_medium_10", new Rule(true, 1180, 21)),
            new Task("morytania_medium_11", new Rule(true, 1180, 22))
        }),
        new Tier("morytania_hard", 6317, new Task[] {
            new Task("morytania_hard_01", new Rule(true, 1180, 23)),
            new Task("morytania_hard_02", new Rule(true, 1180, 24)),
            new Task("morytania_hard_03", new Rule(true, 1180, 25)),
            new Task("morytania_hard_04", new Rule(true, 1180, 26)),
            new Task("morytania_hard_05", new Rule(true, 1180, 27)),
            new Task("morytania_hard_06", new Rule(true, 1180, 28)),
            new Task("morytania_hard_07", new Rule(true, 1180, 29)),
            new Task("morytania_hard_08", new Rule(true, 1180, 30)),
            new Task("morytania_hard_09", new Rule(true, 1181, 1)),
            new Task("morytania_hard_10", new Rule(true, 1181, 2))
        }),
        new Tier("morytania_elite", 6318, new Task[] {
            new Task("morytania_elite_01", new Rule(true, 1181, 3)),
            new Task("morytania_elite_02", new Rule(true, 1181, 4)),
            new Task("morytania_elite_03", new Rule(true, 1181, 5)),
            new Task("morytania_elite_04", new Rule(true, 1181, 6)),
            new Task("morytania_elite_05", new Rule(true, 1181, 7)),
            new Task("morytania_elite_06", new Rule(true, 1181, 8))
        }),
        new Tier("varrock_easy", 6319, new Task[] {
            new Task("varrock_easy_01", new Rule(true, 1176, 1)),
            new Task("varrock_easy_02", new Rule(true, 1176, 2)),
            new Task("varrock_easy_03", new Rule(true, 1176, 3)),
            new Task("varrock_easy_04", new Rule(true, 1176, 4)),
            new Task("varrock_easy_05", new Rule(true, 1176, 5)),
            new Task("varrock_easy_06", new Rule(true, 1176, 6)),
            new Task("varrock_easy_07", new Rule(true, 1176, 7)),
            new Task("varrock_easy_08", new Rule(true, 1176, 8)),
            new Task("varrock_easy_09", new Rule(true, 1176, 9)),
            new Task("varrock_easy_10", new Rule(true, 1176, 10)),
            new Task("varrock_easy_11", new Rule(true, 1176, 11)),
            new Task("varrock_easy_12", new Rule(true, 1176, 12)),
            new Task("varrock_easy_13", new Rule(true, 1176, 13)),
            new Task("varrock_easy_14", new Rule(true, 1176, 14))
        }),
        new Tier("varrock_medium", 6320, new Task[] {
            new Task("varrock_medium_01", new Rule(true, 1176, 15)),
            new Task("varrock_medium_02", new Rule(true, 1176, 16)),
            new Task("varrock_medium_03", new Rule(true, 1176, 18)),
            new Task("varrock_medium_04", new Rule(true, 1176, 19)),
            new Task("varrock_medium_05", new Rule(true, 1176, 20)),
            new Task("varrock_medium_06", new Rule(true, 1176, 21)),
            new Task("varrock_medium_07", new Rule(true, 1176, 22)),
            new Task("varrock_medium_08", new Rule(true, 1176, 23)),
            new Task("varrock_medium_09", new Rule(true, 1176, 24)),
            new Task("varrock_medium_10", new Rule(true, 1176, 25)),
            new Task("varrock_medium_11", new Rule(true, 1176, 26)),
            new Task("varrock_medium_12", new Rule(true, 1176, 27)),
            new Task("varrock_medium_13", new Rule(true, 1176, 28))
        }),
        new Tier("varrock_hard", 6321, new Task[] {
            new Task("varrock_hard_01", new Rule(true, 1176, 29)),
            new Task("varrock_hard_02", new Rule(true, 1176, 30)),
            new Task("varrock_hard_03", new Rule(true, 1176, 31)),
            new Task("varrock_hard_04", new Rule(true, 1177, 0)),
            new Task("varrock_hard_05", new Rule(true, 1177, 1)),
            new Task("varrock_hard_06", new Rule(true, 1177, 2)),
            new Task("varrock_hard_07", new Rule(true, 1177, 3)),
            new Task("varrock_hard_08", new Rule(true, 1177, 4)),
            new Task("varrock_hard_09", new Rule(true, 1177, 5)),
            new Task("varrock_hard_10", new Rule(true, 1177, 6))
        }),
        new Tier("varrock_elite", 6322, new Task[] {
            new Task("varrock_elite_01", new Rule(true, 1177, 7)),
            new Task("varrock_elite_02", new Rule(true, 1177, 8)),
            new Task("varrock_elite_03", new Rule(true, 1177, 9)),
            new Task("varrock_elite_04", new Rule(true, 1177, 10)),
            new Task("varrock_elite_05", new Rule(true, 1177, 11))
        }),
        new Tier("western-provinces_easy", 6327, new Task[] {
            new Task("western-provinces_easy_01", new Rule(true, 1182, 1)),
            new Task("western-provinces_easy_02", new Rule(true, 1182, 2)),
            new Task("western-provinces_easy_03", new Rule(true, 1182, 3)),
            new Task("western-provinces_easy_04", new Rule(true, 1182, 4)),
            new Task("western-provinces_easy_05", new Rule(true, 1182, 5)),
            new Task("western-provinces_easy_06", new Rule(true, 1182, 6)),
            new Task("western-provinces_easy_07", new Rule(true, 1182, 7)),
            new Task("western-provinces_easy_08", new Rule(true, 1182, 8)),
            new Task("western-provinces_easy_09", new Rule(true, 1182, 9)),
            new Task("western-provinces_easy_10", new Rule(true, 1182, 10)),
            new Task("western-provinces_easy_11", new Rule(true, 1182, 11))
        }),
        new Tier("western-provinces_medium", 6328, new Task[] {
            new Task("western-provinces_medium_01", new Rule(true, 1182, 12)),
            new Task("western-provinces_medium_02", new Rule(true, 1182, 13)),
            new Task("western-provinces_medium_03", new Rule(true, 1182, 14)),
            new Task("western-provinces_medium_04", new Rule(true, 1182, 15)),
            new Task("western-provinces_medium_05", new Rule(true, 1182, 16)),
            new Task("western-provinces_medium_06", new Rule(true, 1182, 17)),
            new Task("western-provinces_medium_07", new Rule(true, 1182, 18)),
            new Task("western-provinces_medium_08", new Rule(true, 1182, 19)),
            new Task("western-provinces_medium_09", new Rule(true, 1182, 20)),
            new Task("western-provinces_medium_10", new Rule(true, 1182, 21)),
            new Task("western-provinces_medium_11", new Rule(true, 1182, 22)),
            new Task("western-provinces_medium_12", new Rule(true, 1182, 23)),
            new Task("western-provinces_medium_13", new Rule(true, 1182, 24))
        }),
        new Tier("western-provinces_hard", 6329, new Task[] {
            new Task("western-provinces_hard_01", new Rule(true, 1182, 25)),
            new Task("western-provinces_hard_02", new Rule(true, 1182, 26)),
            new Task("western-provinces_hard_03", new Rule(true, 1182, 27)),
            new Task("western-provinces_hard_04", new Rule(true, 1182, 28)),
            new Task("western-provinces_hard_05", new Rule(true, 1182, 29)),
            new Task("western-provinces_hard_06", new Rule(true, 1182, 30)),
            new Task("western-provinces_hard_07", new Rule(true, 1182, 31)),
            new Task("western-provinces_hard_08", new Rule(true, 1183, 0)),
            new Task("western-provinces_hard_09", new Rule(true, 1183, 1)),
            new Task("western-provinces_hard_10", new Rule(true, 1183, 2)),
            new Task("western-provinces_hard_11", new Rule(true, 1183, 3)),
            new Task("western-provinces_hard_12", new Rule(true, 1183, 4)),
            new Task("western-provinces_hard_13", new Rule(true, 1183, 5))
        }),
        new Tier("western-provinces_elite", 6330, new Task[] {
            new Task("western-provinces_elite_01", new Rule(true, 1183, 6)),
            new Task("western-provinces_elite_02", new Rule(true, 1183, 7)),
            new Task("western-provinces_elite_03", new Rule(true, 1183, 8)),
            new Task("western-provinces_elite_04", new Rule(true, 1183, 9)),
            new Task("western-provinces_elite_05", new Rule(true, 1183, 12)),
            new Task("western-provinces_elite_06", new Rule(true, 1183, 13)),
            new Task("western-provinces_elite_07", new Rule(true, 1183, 14))
        }),
        new Tier("wilderness_easy", 6323, new Task[] {
            new Task("wilderness_easy_01", new Rule(true, 1192, 1)),
            new Task("wilderness_easy_02", new Rule(true, 1192, 2)),
            new Task("wilderness_easy_03", new Rule(true, 1192, 3)),
            new Task("wilderness_easy_04", new Rule(true, 1192, 4)),
            new Task("wilderness_easy_05", new Rule(true, 1192, 5)),
            new Task("wilderness_easy_06", new Rule(true, 1192, 6)),
            new Task("wilderness_easy_07", new Rule(true, 1192, 7)),
            new Task("wilderness_easy_08", new Rule(true, 1192, 8)),
            new Task("wilderness_easy_09", new Rule(true, 1192, 9)),
            new Task("wilderness_easy_10", new Rule(true, 1192, 10)),
            new Task("wilderness_easy_11", new Rule(true, 1192, 11)),
            new Task("wilderness_easy_12", new Rule(true, 1192, 12))
        }),
        new Tier("wilderness_medium", 6324, new Task[] {
            new Task("wilderness_medium_01", new Rule(true, 1192, 13)),
            new Task("wilderness_medium_02", new Rule(true, 1192, 14)),
            new Task("wilderness_medium_03", new Rule(true, 1192, 15)),
            new Task("wilderness_medium_04", new Rule(true, 1192, 16)),
            new Task("wilderness_medium_05", new Rule(true, 1192, 18)),
            new Task("wilderness_medium_06", new Rule(true, 1192, 19)),
            new Task("wilderness_medium_07", new Rule(true, 1192, 20)),
            new Task("wilderness_medium_08", new Rule(true, 1192, 21)),
            new Task("wilderness_medium_09", new Rule(true, 1192, 22)),
            new Task("wilderness_medium_10", new Rule(true, 1192, 23)),
            new Task("wilderness_medium_11", new Rule(true, 1192, 24))
        }),
        new Tier("wilderness_hard", 6325, new Task[] {
            new Task("wilderness_hard_01", new Rule(true, 1192, 25)),
            new Task("wilderness_hard_02", new Rule(true, 1192, 26)),
            new Task("wilderness_hard_03", new Rule(true, 1192, 27)),
            new Task("wilderness_hard_04", new Rule(true, 1192, 28)),
            new Task("wilderness_hard_05", new Rule(true, 1192, 29)),
            new Task("wilderness_hard_06", new Rule(true, 1192, 30)),
            new Task("wilderness_hard_07", new Rule(true, 1192, 31)),
            new Task("wilderness_hard_08", new Rule(true, 1193, 0)),
            new Task("wilderness_hard_09", new Rule(true, 1193, 1)),
            new Task("wilderness_hard_10", new Rule(true, 1193, 2))
        }),
        new Tier("wilderness_elite", 6326, new Task[] {
            new Task("wilderness_elite_01", new Rule(true, 1193, 3)),
            new Task("wilderness_elite_02", new Rule(true, 1193, 5)),
            new Task("wilderness_elite_03", new Rule(true, 1193, 7)),
            new Task("wilderness_elite_04", new Rule(true, 1193, 8)),
            new Task("wilderness_elite_05", new Rule(true, 1193, 9)),
            new Task("wilderness_elite_06", new Rule(true, 1193, 10)),
            new Task("wilderness_elite_07", new Rule(true, 1193, 11))
        })
    ));

    static final class Tier
    {
        final String id;
        final int countVarbit;
        final Task[] tasks;
        Tier(String id, int countVarbit, Task[] tasks) { this.id = id; this.countVarbit = countVarbit; this.tasks = tasks; }
    }
    static final class Task
    {
        final String id;
        final Rule[] rules;
        Task(String id, Rule... rules) { this.id = id; this.rules = rules; }
    }
    static final class Rule
    {
        final boolean varp;
        final int id;
        final int value;
        Rule(boolean varp, int id, int value) { this.varp = varp; this.id = id; this.value = value; }
        boolean completed(int observed) { return varp ? (observed & (1 << value)) != 0 : observed >= value; }
    }
}
