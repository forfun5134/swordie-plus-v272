package net.swordie.ms.world.field.modules;


import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.runestones.RuneStone;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.constants.QuestConstants;
import net.swordie.ms.handlers.user.ClientRecordHandler;
import net.swordie.ms.util.Util;
import net.swordie.ms.world.events.SunnySunday;
import net.swordie.ms.world.field.Field;

import java.util.Collections;

/**
 * Created on 08/02/2022.
 *
 * @author Asura
 */
public class RuneStoneFieldModule {

    public static double getRuneCurseMultiplier(Char chr, Field field) {
        if (chr == null || field == null || field.getInstance() != null || chr.getInstance() != null) {
            return 100D;
        }

        if (chr.hasSkillOnCooldown(RuneStone.SEALED_RUNE_POWER)) {
            return 100D; // Not affected by curse if chr has sealed rune power
        }

        if (field.getRuneStone() == null) {
            return 100D;
        }

        var runeStone = field.getRuneStone();
        return GameConstants.RUNE_CURSE_RATES[Math.min(runeStone.getCurseLevel(), GameConstants.RUNE_CURSE_RATES.length - 1)];
    }

    /** Whether runes can appear in this field at all: GMS tells only these fields about their rune stone on entry. */
    public static boolean hostsRunes(Field field) {
        return field.isChannelField() && !field.getInfo().isTown()
                && field.getInfo().getAverageMobLevel() >= GameConstants.MIN_LEVEL_FOR_RANDOM_FIELD_OCCURRENCES;
    }

    public static boolean canSpawnRune(Char chr, Field field) {
        if (field.getRuneStone() != null) {
            return false;
        }
        if (field.getNextRuneStoneSpawn() > Util.getCurrentTimeLong()) {
            return false;
        }
        if (!field.isChannelField()) {
            return false;
        }
        if (field.getInfo().isTown()) {
            return false;
        }
        if (field.getInfo().getAverageMobLevel() < GameConstants.MIN_LEVEL_FOR_RANDOM_FIELD_OCCURRENCES) {
            return false;
        }
        if (field.getInfo().getAverageMobLevel() - chr.getLevel() > GameConstants.LEVEL_RANGE_TO_SPAWN_RUNE) {
            return false;
        }

        return true;
    }

    public static void trySpawnRune(Char chr, Field field) {
        if (canSpawnRune(chr, field) && Util.succeedProp(GameConstants.RUNE_SPAWN_CHANCE, 10_000)) {
            var runeStone = RuneStone.getRandomRuneStone(field);
            field.setRuneStone(runeStone);
            field.broadcastPacket(FieldPacket.runeStoneAppear(runeStone));
        }
    }

    public static void useRuneStone(Char chr, Field field, RuneStone runeStone) {
        // GMS v265 order; COMPLETE_RUNE has no v265 opcode
        chr.write(FieldPacket.runeActSuccess());
        runeStone.showRuneLiftedToChr(chr);
        field.broadcastPacket(FieldPacket.runeStoneDisappear(chr.getId()));
        chr.write(FieldPacket.runeStoneSkillAck(runeStone.getRuneType()));
        // the client keeps its request lock from the rune use until this, as GMS sends it
        chr.write(WvsContext.statChanged(chr, Collections.emptyMap(), true));

        field.setRuneStone(null);
        net.swordie.ms.client.character.achievement.MapleAchievements.onRuneUse(chr, runeStone.getRuneType().getVal());

        field.setNextRuneStoneSpawn(System.currentTimeMillis()
                + SunnySunday.runeMinutes(field, GameConstants.RUNE_RESPAWN_TIME) * 60 * 1000L);
        countUse(chr);
    }

    /** The runes a character used: quest-ex 500321 "ROC=<n>", then the rune record 1903 as GMS sends it. */
    static void countUse(Char chr) {
        int used = usedRunes(chr) + 1;
        ClientRecordHandler.setQuestEx(chr, QuestConstants.RUNE_COUNT, "ROC=" + used);
        ClientRecordHandler.setQuestEx(chr, QuestConstants.RUNE_STATE, "runeCountForSpecial=" + used);
        sendRuneRecord(chr);
    }

    /** Leaving a field where runes appear, GMS resets quest-ex 1903 to the use count alone. */
    public static void onLeaving(Char chr, Field field) {
        if (usedRunes(chr) > 0 && hasRunes(field)) {
            sendRuneRecord(chr);
        }
    }

    private static boolean hasRunes(Field field) {
        return field.isChannelField() && !field.getInfo().isTown()
                && field.getInfo().getAverageMobLevel() >= GameConstants.MIN_LEVEL_FOR_RANDOM_FIELD_OCCURRENCES;
    }

    static int usedRunes(Char chr) {
        Quest record = chr.getQuestManager().getQuestById(QuestConstants.RUNE_COUNT);
        if (record == null || !record.getQRValue().startsWith("ROC=")) {
            return 0;
        }
        try {
            return Integer.parseInt(record.getQRValue().substring(4).replace(";", ""));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static void sendRuneRecord(Char chr) {
        ClientRecordHandler.setQuestEx(chr, QuestConstants.RUNE_STATE, "");
        ClientRecordHandler.setQuestEx(chr, QuestConstants.RUNE_STATE, "runeCountForSpecial=" + usedRunes(chr));
    }
}
