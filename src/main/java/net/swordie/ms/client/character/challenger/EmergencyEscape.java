package net.swordie.ms.client.character.challenger;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.connection.packet.Effect;
import net.swordie.ms.connection.packet.UserPacket;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.model.MessagePacket;

import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.IndieBuffIcon;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.IndieNotDamaged;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.MitsuhideStigma;

/**
 * Quanah's temporary mapae: a lethal hit in a Quanah field takes one of the Inspector's lives instead (Mapae's
 * Blessing, its icon counting the lives left); with none left the character dies, the round resets, and the revive goes
 * to the Emergency Escape.
 */
public final class EmergencyEscape {

    static final int MAPAE_BLESSING = 80010581;
    static final int BLESSING_LEVEL = 1;
    static final int NO_HP_SHOWN = -1;
    static final int REVIVE_GUARD = 80004194;
    static final int REVIVE_GUARD_MS = 2000;
    static final int FOREVER_MS = Integer.MAX_VALUE;
    public static final int ESCAPE_FIELD = 693100010;
    static final int QUANAH_FIELD_PREFIX = 693;
    static final int FIELD_PREFIX_DIVISOR = 1_000_000;

    private EmergencyEscape() {
    }

    static boolean isQuanahField(int fieldId) {
        return fieldId / FIELD_PREFIX_DIVISOR == QUANAH_FIELD_PREFIX;
    }

    private static boolean applies(Char chr) {
        return chr.getAccount() != null && ChallengerWorld.isLeapTarget(chr.getAccount().getWorldId())
                && chr.getQuestManager() != null && isQuanahField(chr.getFieldID());
    }

    static int lives(QuestManager qm) {
        Quest inspector = qm.getQuestById(DimensionalMissions.INSPECTOR);
        String life = inspector == null ? null : inspector.getProperty(DimensionalMissions.LIFE);
        try {
            return life == null || life.isEmpty() ? DimensionalMissions.LIVES : Integer.parseInt(life);
        } catch (NumberFormatException e) {
            return DimensionalMissions.LIVES;
        }
    }

    /** A lethal hit with a life left: the life goes, HP is full and the next 2 s are safe. */
    public static boolean saveFromDeath(Char chr) {
        if (!applies(chr)) {
            return false;
        }
        QuestManager qm = chr.getQuestManager();
        int left = lives(qm) - 1;
        if (left < 0) {
            return false;
        }
        Quest inspector = qm.getOrCreateExRecord(DimensionalMissions.INSPECTOR);
        inspector.convertQRValueToProperties();
        inspector.setProperty(DimensionalMissions.LIFE, left);
        chr.write(WvsContext.message(MessagePacket.questRecordExMessage(inspector)));
        showLives(chr, left);
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        Option stigma = new Option(1, REVIVE_GUARD, REVIVE_GUARD_MS);
        stigma.setInMillis(true);
        tsm.putCharacterStatValue(MitsuhideStigma, stigma, true);
        Option guard = new Option(1, REVIVE_GUARD, REVIVE_GUARD_MS);
        guard.setInMillis(true);
        tsm.putCharacterStatValue(IndieNotDamaged, guard, true);
        tsm.sendSetStatPacket();
        chr.heal(chr.getMaxHP());
        chr.write(UserPacket.effect(Effect.skillAffected(MAPAE_BLESSING, BLESSING_LEVEL, NO_HP_SHOWN)));
        return true;
    }

    /** The Mapae's Blessing icon, its count the lives left (none: no icon). */
    public static void showLives(Char chr, int lives) {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        Option old = tsm.getOptByCTSAndSkill(IndieBuffIcon, MAPAE_BLESSING);
        if (old != null && old.nOption == lives) {
            return;
        }
        if (lives <= 0) {
            if (old != null) {
                tsm.removeIndieStat(IndieBuffIcon, old);
            }
        } else {
            Option icon = new Option(lives, MAPAE_BLESSING, FOREVER_MS);
            icon.setInMillis(true);
            tsm.putCharacterStatValue(IndieBuffIcon, icon, true);
            tsm.sendSetStatPacket();
        }
    }

    /** Field entry in Quanah World: the blessing's icon as the Inspector record counts the lives. */
    public static void onFieldEnter(Char chr) {
        QuestManager qm = chr.getQuestManager();
        if (chr.getAccount() == null || !ChallengerWorld.isLeapTarget(chr.getAccount().getWorldId()) || qm == null) {
            return;
        }
        giveFirstLives(chr, qm);
        showLives(chr, lives(qm));
    }

    /** The Inspector record's lives at the first entry, as GMS sends them. */
    static void giveFirstLives(Char chr, QuestManager qm) {
        Quest inspector = qm.getOrCreateExRecord(DimensionalMissions.INSPECTOR);
        if (!inspector.hasProperty(DimensionalMissions.LIFE)) {
            inspector.setProperty(DimensionalMissions.LIFE, DimensionalMissions.LIVES);
            chr.write(WvsContext.message(MessagePacket.questRecordExMessage(inspector)));
        }
    }

    /** The death that no life saved: the round resets before the character falls (GMS's order). */
    public static void onDeath(Char chr) {
        if (applies(chr)) {
            DimensionalMissions.resetRound(chr);
        }
    }

    /** A character who died in a Quanah field gets back up in the Emergency Escape. */
    public static boolean escapes(Char chr) {
        return applies(chr);
    }
}
