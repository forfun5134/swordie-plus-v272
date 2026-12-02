package net.swordie.ms.connection.packet;

import net.swordie.ms.constants.QuestConstants;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.union.UnionBoard;
import net.swordie.ms.client.character.union.UnionMember;
import net.swordie.ms.client.character.union.UnionStatResult;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.life.mob.Mob;

import java.util.List;
import java.util.stream.Collectors;

/**
 * @author Sjonnie
 * Created on 10/10/2018.
 */
public class CUIHandler {

    /** TOWER_OF_OZ_TIMER_INFO: the timer type, its state and the quest that keeps it. */
    private static final int OZ_TIMER_TYPE = 1, OZ_TIMER_IDLE = 0, OZ_TIMER_PAUSE = 1, OZ_TIMER_COUNTDOWN = 2, OZ_TIMER_END = 3,
            OZ_TIMER_QUEST = QuestConstants.TOWER_OF_OZ_TIMER;
    /** The floor timer's type: no client window has it (272 0x1454aaf80 builds types 1-8 only), so 0x144989c70 drops it. */
    private static final int OZ_FLOOR_TIMER_TYPE = 0, OZ_FLOOR_TIMER_QUEST = QuestConstants.TOWER_OF_OZ_FLOOR_TIMER;

    /**
     * Opens the Legion window (client 0x143ec10d0): int unclaimed raid coins (the Claim Coins tooltip shows it against
     * the rank's coinStackMax), byte (1 = open on the artifact tab), then the union block 0x1411ffc00 that
     * UNION_ASSIGN_RESULT also carries.
     */
    public static OutPacket unionResult(int coin, int rank, List<Char> eligibleChars, UnionBoard activeBoard,
                                        UnionMember mobileMember, UnionMember labMember, UnionMember labEnhancedMember) {
        OutPacket outPacket = new OutPacket(OutHeader.UNION_RESULT);

        outPacket.encodeInt(coin);
        outPacket.encodeByte(false); // open on the artifact tab
        outPacket.encodeInt(rank);

        outPacket.encodeInt(eligibleChars.size());
        for (Char chr : eligibleChars) {
            chr.createUnionMember().encode(outPacket, true);
        }

        outPacket.encodeInt(activeBoard.getActiveMembers().size());
        for (UnionMember unionMember : activeBoard.getActiveMembers()) {
            unionMember.encode(outPacket);
        }
        outPacket.encodeByte(mobileMember != null);
        if (mobileMember != null) {
            mobileMember.encode(outPacket);
        }
        outPacket.encodeByte(labMember != null);
        if (labMember != null) {
            labMember.encode(outPacket);
        }
        outPacket.encodeByte(labEnhancedMember != null);
        if (labEnhancedMember != null) {
            labEnhancedMember.encode(outPacket);
        }
        outPacket.encodeByte(false); // v265: one more optional member
        encodeSpecialMembers(outPacket);
        return outPacket;
    }
    
    /**
     * The 5 Legion presets, sent with the Legion window (client 0x1412011b0 -> 0x141200ee0 per preset): byte has; if
     * has: 8 ints (synergy grid), int n, n x union member (0x1411ff020). It used to send the eligible list as preset 1's
     * members.
     */
    public static OutPacket unionPresets(net.swordie.ms.client.character.union.Union union) {
        OutPacket outPacket = new OutPacket(OutHeader.UNION_PRESETS);
        for (int p = 0; p < net.swordie.ms.client.character.union.Union.MAX_PRESETS; p++) {
            UnionBoard board = union.hasPresetUnlocked(p) ? union.getBoardByPreset(p) : null;
            outPacket.encodeByte(board != null);
            if (board == null) {
                continue;
            }
            List<Integer> grid = board.getSynergyGrid();
            for (int i = 0; i < 8; i++) {
                outPacket.encodeInt(grid != null && i < grid.size() ? grid.get(i) : i);
            }
            var members = board.getActiveMembers().stream().filter(UnionMember::hasChr).collect(Collectors.toList());
            outPacket.encodeInt(members.size());
            for (UnionMember m : members) {
                m.encode(outPacket, false);
            }
        }
        return outPacket;
    }

    /**
     * The union block's last map (reader 0x140eb8340, kept at the union manager +0xb0): compact count, then per entry
     * int key, byte has, union member. GMS lists only special members (type 6) there, never the Legion Champions,
     * which the Champion tab reads from their quest records.
     */
    private static void encodeSpecialMembers(OutPacket outPacket) {
        outPacket.encodeCompactInt(0);
    }

    public static OutPacket unionStatResult(UnionStatResult result) {
        OutPacket outPacket = new OutPacket(OutHeader.UNION_STAT_RESULT);
        result.encode(outPacket);
        return outPacket;
    }

    public static OutPacket unionAssignResult(int rank, List<Char> eligibleChars, UnionBoard activeBoard,
                                              UnionMember mobileMember, UnionMember labMember, UnionMember labEnhancedMember) {
        OutPacket outPacket = new OutPacket(OutHeader.UNION_ASSIGN_RESULT);

        outPacket.encodeInt(rank);

        outPacket.encodeInt(eligibleChars.size());
        for (Char chr : eligibleChars) {
            chr.createUnionMember().encode(outPacket, true);
        }

        var activeMembers = activeBoard.getActiveMembers().stream()
                .filter(UnionMember::hasChr)
                .collect(Collectors.toSet());
        outPacket.encodeInt(activeMembers.size());
        for (UnionMember unionMember : activeMembers) {
            unionMember.encode(outPacket, false);
        }
        outPacket.encodeByte(mobileMember != null);
        if (mobileMember != null) {
            mobileMember.encode(outPacket, false);
        }
        outPacket.encodeByte(labMember != null);
        if (labMember != null) {
            labMember.encode(outPacket, false);
        }
        outPacket.encodeByte(labEnhancedMember != null);
        if (labEnhancedMember != null) {
            labEnhancedMember.encode(outPacket, false);
        }
        outPacket.encodeByte(false); // v265: one more optional member
        encodeSpecialMembers(outPacket);
        return outPacket;
    }
    
    /**
     * Unclaimed-coin timer (client 0x143ec46e0): seconds until the unclaimed raid coins reach the cap, then the cap.
     * When the time runs out (or at 0 while QR 18098 coin equals the cap) the client shows the "coins full" popup;
     * a negative time removes the timer.
     */
    public static OutPacket unionCoin(int secondsUntilFull, int cap) {
        OutPacket outPacket = new OutPacket(OutHeader.UNION_COIN);

        outPacket.encodeInt(secondsUntilFull);
        outPacket.encodeInt(cap);

        return outPacket;
    }

    /** Unclaimed coin count for an open Legion window (v271 0x1444f7060: read only while the window exists). */
    public static OutPacket unionUnclaimedCoin(int coins) {
        OutPacket outPacket = new OutPacket(OutHeader.UNION_UNCLAIMED_COIN);

        outPacket.encodeInt(coins);

        return outPacket;
    }

    /** Legion window refusal (client 0x144911970): 1/2 busy, 3 incapacitated, 4 in the middle of a task. */
    public static OutPacket unionRequestFail(int reason) {
        OutPacket outPacket = new OutPacket(OutHeader.UNION_REQUEST_FAIL);

        outPacket.encodeShort(reason);

        return outPacket;
    }
    
    public static OutPacket unionRaidDamage(long damage) {
        OutPacket outPacket = new OutPacket(OutHeader.UNION_RAID_DAMAGE);

        outPacket.encodeLong(damage);

        return outPacket;
    }
    
    public static OutPacket unionRaidCoin(int coin, boolean noCoinAnimation) {
        OutPacket outPacket = new OutPacket(OutHeader.UNION_RAID_COIN);

        outPacket.encodeInt(coin);
        outPacket.encodeByte(noCoinAnimation); // No Coin Animation

        return outPacket;
    }

    public static OutPacket unionRaidBossUpdate(Mob shield, Mob boss) {
        return unionRaidBossUpdate(shield.getTemplateId(), boss.getTemplateId(), shield.getHp(), shield.getMaxHp(), boss.getHp(), boss.getMaxHp());
    }
    
    public static OutPacket unionRaidBossUpdate(int template, int template2, long curHP, long maxHP, long curHP2, long maxHP2) {
        OutPacket outPacket = new OutPacket(OutHeader.UNION_RAID_BOSS_UPDATE);

        outPacket.encodeInt(template);
        outPacket.encodeLong(curHP);
        outPacket.encodeLong(maxHP);
        outPacket.encodeInt(template2);
        outPacket.encodeLong(curHP2);
        outPacket.encodeLong(maxHP2);

        return outPacket;
    }

    public static OutPacket towerOfOzUpdate(boolean pause, int remainingTimeMS, int maxTimeMS) {
        return towerOfOzTimer(pause ? OZ_TIMER_PAUSE : OZ_TIMER_COUNTDOWN, remainingTimeMS, maxTimeMS);
    }

    /** Outside a run (login, the lobby): the full time the next run gets, not counting. */
    public static OutPacket towerOfOzIdle(int timeMS) {
        return towerOfOzTimer(OZ_TIMER_IDLE, timeMS, timeMS);
    }

    /** The run is over or the character left the tower: GMS's state 3, with -1 ms and no max. */
    public static OutPacket towerOfOzEnd() {
        return towerOfOzTimer(OZ_TIMER_END, -1, 0);
    }

    /** The end of a floor's own timer (quest 42029), sent as a floor is left and on the lobby return. */
    public static OutPacket towerOfOzFloorTimerEnd() {
        return towerOfOzTimer(OZ_FLOOR_TIMER_TYPE, OZ_TIMER_END, -1, 0, OZ_FLOOR_TIMER_QUEST);
    }

    private static OutPacket towerOfOzTimer(int state, int remainingTimeMS, int maxTimeMS) {
        return towerOfOzTimer(OZ_TIMER_TYPE, state, remainingTimeMS, maxTimeMS, OZ_TIMER_QUEST);
    }

    private static OutPacket towerOfOzTimer(int type, int state, int remainingTimeMS, int maxTimeMS, int questId) {
        OutPacket outPacket = new OutPacket(OutHeader.TOWER_OF_OZ_TIMER_INFO);

        outPacket.encodeInt(type);
        outPacket.encodeInt(state);
        outPacket.encodeInt(remainingTimeMS);
        outPacket.encodeInt(0); // meaning not mapped
        outPacket.encodeInt(maxTimeMS);
        outPacket.encodeInt(questId);

        return outPacket;
    }
}
