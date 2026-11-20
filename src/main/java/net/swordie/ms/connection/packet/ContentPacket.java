package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.MonsterParkResult;
import net.swordie.ms.client.character.union.ChampionInfo;
import net.swordie.ms.client.character.union.ChampionRaidField;
import net.swordie.ms.client.character.union.ChampionRaidResult;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.constants.FeatureValues;
import net.swordie.ms.client.character.MonsterPark;
import net.swordie.ms.handlers.header.OutHeader;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.List;
import java.util.SortedMap;

/** Builders for content systems (professions, Monster Park, ...). */
public class ContentPacket {
    private static final Logger log = LogManager.getLogger();

    /** Gathering finished: int chrId (user pool prefix, router 0x1450d70d0), byte success (handler 0x144aec970). */
    public static OutPacket gatherResult(int chrId, boolean success) {
        OutPacket outPacket = new OutPacket(OutHeader.GATHER_RESULT);
        outPacket.encodeInt(chrId);
        outPacket.encodeByte(success);
        return outPacket;
    }

    /**
     * The Maple Guide's boss reward preview: 1 flag (the client reads nothing else unless it is 1), the boss list
     * (int n, n x (int boss key, int k, k x int item)), then int m, m x (S category, that category's boss list).
     */
    public static OutPacket contentsGuideRewardList(SortedMap<Integer, int[]> bossRewards,
                                                    SortedMap<String, SortedMap<Integer, int[]>> categories) {
        OutPacket outPacket = new OutPacket(OutHeader.CONTENTS_GUIDE_REWARD_LIST);
        outPacket.encodeByte(true);
        encodeContentsGuideRewards(outPacket, bossRewards);
        outPacket.encodeInt(categories.size());
        categories.forEach((category, rewards) -> {
            outPacket.encodeString(category);
            encodeContentsGuideRewards(outPacket, rewards);
        });
        return outPacket;
    }

    private static void encodeContentsGuideRewards(OutPacket outPacket, SortedMap<Integer, int[]> rewards) {
        outPacket.encodeInt(rewards.size());
        rewards.forEach((key, items) -> {
            outPacket.encodeInt(key);
            outPacket.encodeInt(items.length);
            for (int item : items) {
                outPacket.encodeInt(item);
            }
        });
    }

    /** Free clears shown in the Monster Park window when no character is given. */
    public static final int MONSTER_PARK_SHOWN_FREE = MonsterPark.WORLD_FREE_CLEARS;

    public static OutPacket monsterParkResult(MonsterParkResult result) {
        OutPacket outPacket = new OutPacket(OutHeader.MONSTER_PARK_RESULT);
        result.encode(outPacket);
        return outPacket;
    }

    /**
     * Opens the Monster Park window for one gate: MONSTER_PARK_RESULT kind 1: int window (1 = Monster Park), int gate,
     * 6 ints (world free allowance, world clear limit, character clear limit, the two ticket items,
     * the Maple Point price), int n, n x (int gate, int index, S name, S map mark, int min level, int max level, int
     * story quest).
     */
    public static OutPacket monsterParkWindow(int gate) {
        return monsterParkWindow(gate, MONSTER_PARK_SHOWN_FREE, MonsterPark.WORLD_CLEARS, MonsterPark.CHAR_CLEARS);
    }

    /** Limits for the current profile. Counters are sent separately by MonsterPark.openWindow. */
    public static OutPacket monsterParkWindow(net.swordie.ms.client.character.Char chr, int gate) {
        return MonsterPark.unlimited(chr)
                ? monsterParkWindow(gate, Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MAX_VALUE)
                : monsterParkWindow(gate);
    }

    private static OutPacket monsterParkWindow(int gate, int freeLimit, int worldLimit, int characterLimit) {
        OutPacket outPacket = new OutPacket(OutHeader.MONSTER_PARK_RESULT);
        outPacket.encodeInt(1);
        outPacket.encodeInt(1);
        outPacket.encodeInt(gate);
        // v271: reader 0x1426CF440; counter labels 0x1426CFA90; availability 0x1426D0010.
        outPacket.encodeInt(freeLimit);
        outPacket.encodeInt(worldLimit);
        outPacket.encodeInt(characterLimit);
        outPacket.encodeInt(MonsterPark.FREE_TICKET);
        outPacket.encodeInt(MonsterPark.CASH_TICKET);
        outPacket.encodeInt(0);
        List<MonsterPark.Dungeon> dungeons = MonsterPark.getDungeons(gate);
        outPacket.encodeInt(dungeons.size());
        for (int i = 0; i < dungeons.size(); i++) {
            MonsterPark.Dungeon d = dungeons.get(i);
            outPacket.encodeInt(gate);
            outPacket.encodeInt(i);
            outPacket.encodeString(d.name());
            outPacket.encodeString(d.mapMark());
            outPacket.encodeInt(d.minLevel());
            outPacket.encodeInt(d.maxLevel());
            outPacket.encodeInt(d.quest());
        }
        return outPacket;
    }

    /**
     * UNION_CHAMPION_RESULT 592 (client 0x1421e6560): int type (0 register, 1 release, 2 rank up), int code
     * (0 = done; register 1 duplicate, 2 level, 3 live value, 4 job, else common; release 7 not this character,
     * 8 live value, else common; rank up 7 not this character, 9 rank max, 10 live value, 11 busy, else common),
     * and for a done rank up two bytes for the result dialog (old rank, new rank).
     */
    public static OutPacket championResult(int type, int code, int oldRank, int newRank) {
        OutPacket outPacket = new OutPacket(OutHeader.UNION_CHAMPION_RESULT);
        outPacket.encodeInt(type);
        outPacket.encodeInt(code);
        if (type == 2 && code == 0) {
            outPacket.encodeByte(oldRank);
            outPacket.encodeByte(newRank);
        }
        return outPacket;
    }

    public static OutPacket championInfo(ChampionInfo info) {
        OutPacket outPacket = new OutPacket(OutHeader.UNION_CHAMPION_INFO);
        info.encode(outPacket);
        return outPacket;
    }

    /**
     * Everything the Champion Raid's member for this slot needs: each ChampionInfo part, the CharacterData left out
     * when the character can't be encoded.
     *
     * @param settings the raid owner's world's settings (a member isn't attached to the account)
     */
    public static List<OutPacket> championInfoAll(int slot, Char c, FeatureValues settings) {
        List<OutPacket> list = new ArrayList<>();
        for (ChampionInfo.Part part : ChampionInfo.Part.values()) {
            try {
                list.add(championInfo(ChampionInfo.of(part, slot, c, settings)));
            } catch (RuntimeException e) {
                log.error(String.format("Champion info part %s for character %d in slot %d", part, c.getId(), slot),
                        e);
            }
        }
        return list;
    }

    public static OutPacket championRaidResult(ChampionRaidResult result) {
        OutPacket outPacket = new OutPacket(OutHeader.UNION_CHAMPION_RAID_RESULT);
        result.encode(outPacket);
        return outPacket;
    }

    public static OutPacket championRaidField(ChampionRaidField field) {
        OutPacket outPacket = new OutPacket(OutHeader.CHAMPION_RAID_FIELD);
        field.encode(outPacket);
        return outPacket;
    }

    /** One row of the Monster Park Extreme hunt list: the mob, kills so far and kills needed. */
    public record ExtremeHunt(int mobId, int killed, int needed) {
        void encode(OutPacket outPacket) {
            outPacket.encodeInt(mobId);
            outPacket.encodeInt(killed);
            outPacket.encodeInt(needed);
            outPacket.encodeInt(mobId);
        }
    }

    private static final int EXTREME_LIST_TAIL = 2;

    private static void encodeExtremeList(OutPacket outPacket, List<ExtremeHunt> hunt) {
        outPacket.encodeInt(hunt.size());
        hunt.forEach(h -> h.encode(outPacket));
        outPacket.encodeInt(EXTREME_LIST_TAIL);
    }

    /**
     * MONSTER_PARK_EXTREME_START: int seconds left (field timer), the hunt list, then the altar: int hold time in ms,
     * int x, int y, and its key area as offsets from x/y (left, top, right, bottom). The altar starts disabled.
     */
    public static OutPacket monsterParkExtremeStart(int seconds, List<ExtremeHunt> hunt, int holdMs, int x, int y,
                                                    int left, int top, int right, int bottom) {
        OutPacket outPacket = new OutPacket(OutHeader.MONSTER_PARK_EXTREME_START);
        outPacket.encodeInt(seconds);
        encodeExtremeList(outPacket, hunt);
        outPacket.encodeInt(holdMs);
        outPacket.encodeInt(x);
        outPacket.encodeInt(y);
        outPacket.encodeInt(left);
        outPacket.encodeInt(top);
        outPacket.encodeInt(right);
        outPacket.encodeInt(bottom);
        return outPacket;
    }

    /** MONSTER_PARK_EXTREME_RESET: the whole hunt list again. */
    public static OutPacket monsterParkExtremeReset(List<ExtremeHunt> hunt) {
        OutPacket outPacket = new OutPacket(OutHeader.MONSTER_PARK_EXTREME_RESET);
        encodeExtremeList(outPacket, hunt);
        return outPacket;
    }

    /** MONSTER_PARK_EXTREME_HUNT: one row of the hunt list, keyed by mob id (icon and name from the mob). */
    public static OutPacket monsterParkExtremeHunt(int mobId, int killed, int needed) {
        OutPacket outPacket = new OutPacket(OutHeader.MONSTER_PARK_EXTREME_HUNT);
        new ExtremeHunt(mobId, killed, needed).encode(outPacket);
        return outPacket;
    }

    /**
     * MONSTER_PARK_EXTREME_BOSS: Bigfoot is out: int which appearance (1-based), int appearances with a time limit,
     * FT time he leaves, int, int HP in 1/1000, int time on the map in ms.
     */
    public static OutPacket monsterParkExtremeBoss(int appearance, int timedAppearances, long leaveAtMillis,
                                                   int hpPerMille, int durationMs) {
        OutPacket outPacket = new OutPacket(OutHeader.MONSTER_PARK_EXTREME_BOSS);
        outPacket.encodeInt(appearance);
        outPacket.encodeInt(timedAppearances);
        outPacket.encodeFT(net.swordie.ms.util.FileTime.fromEpochMillis(leaveAtMillis));
        outPacket.encodeInt(0); // GMS sends 28 or 34 here; what it counts is unknown
        outPacket.encodeInt(hpPerMille);
        outPacket.encodeInt(durationMs);
        return outPacket;
    }

    /**
     * MONSTER_PARK_EXTREME_ALTAR 2514 (client 0x142488280): int value (sent back in the altar request), int state:
     * 0 disabled, 1 enabled (hold the NPC chat key on it), 2 activating, 3 activated.
     */
    public static OutPacket monsterParkExtremeAltar(int value, int state) {
        OutPacket outPacket = new OutPacket(OutHeader.MONSTER_PARK_EXTREME_ALTAR);
        outPacket.encodeInt(value);
        outPacket.encodeInt(state);
        return outPacket;
    }

    /** DOJANG_RANKING_RESULT's mode that shows the tabs, and the ints of a tab's record. */
    private static final int DOJO_MODE_TABS = 0, DOJO_RECORD_INTS = 8;

    /** One Mu Lung Dojo ranking row: job, level, point (floor * 1000 + 1000 - seconds), rank, name. */
    public record DojoRankRow(int job, int level, int point, int rank, String name) {
    }

    /**
     * One tab of the Mu Lung Dojo ranking window. Record: job, level, this week's point, rank and top %, last week's
     * point, rank and top % (101 = none).
     */
    public record DojoRankTab(int type, int[] record, List<DojoRankRow> rows) {
    }

    /**
     * DOJANG_RANKING_RESULT 298 (client 0x1453c6460 -> window 0x143fb6210, UIWindow4.img/muruengRank): byte mode
     * (0; anything else hides every tab), int, int n, n x (byte type, 8 ints record), int n, n x (byte type, int k,
     * k x (int job, int level, int point, int rank, S name, byte has look [+ 120-byte look])). Types: 0 the Novice
     * tab, 1 (no button), 2 Master, 3-49 / 94-99 Master by job.
     */
    public static OutPacket dojoRanking(List<DojoRankTab> tabs) {
        OutPacket outPacket = new OutPacket(OutHeader.DOJANG_RANKING_RESULT);
        outPacket.encodeByte(DOJO_MODE_TABS);
        outPacket.encodeInt(0); // meaning not mapped
        outPacket.encodeInt(tabs.size());
        for (DojoRankTab t : tabs) {
            outPacket.encodeByte(t.type());
            for (int i = 0; i < DOJO_RECORD_INTS; i++) {
                outPacket.encodeInt(t.record()[i]);
            }
        }
        outPacket.encodeInt(tabs.size());
        for (DojoRankTab t : tabs) {
            outPacket.encodeByte(t.type());
            outPacket.encodeInt(t.rows().size());
            for (DojoRankRow r : t.rows()) {
                outPacket.encodeInt(r.job());
                outPacket.encodeInt(r.level());
                outPacket.encodeInt(r.point());
                outPacket.encodeInt(r.rank());
                outPacket.encodeString(r.name());
                outPacket.encodeByte(false); // has look
            }
        }
        return outPacket;
    }
}
