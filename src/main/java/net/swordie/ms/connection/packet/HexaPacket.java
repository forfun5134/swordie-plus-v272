package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.hexa.HexaErdaConversion;
import net.swordie.ms.client.character.hexa.HexaMessage;
import net.swordie.ms.client.character.hexa.HexaModule;
import net.swordie.ms.client.character.hexa.HexaSkill;
import net.swordie.ms.client.character.hexa.SolErdaItemUseResult;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.constants.HexaConstants;
import net.swordie.ms.handlers.header.OutHeader;

import java.util.List;

/**
 * HEXA Matrix packets. Layouts from the reference tree (WvsContext hexa*, v265.3), checked against the client's readers
 * except the type-specific tail of HEXA_MESSAGE and the type 0 list of HEXA_SKILL_ERDA_CONVERSION.
 */
public class HexaPacket {

    /** The stat change meso tables run to this level; the core's own meso starts at the second one. */
    private static final int STAT_TABLE_LAST_LEVEL = 30, STAT_CHANGE_PAID_LEVEL = 10;

    public static OutPacket message(HexaMessage message) {
        OutPacket outPacket = new OutPacket(OutHeader.HEXA_MESSAGE);
        message.encode(outPacket);
        return outPacket;
    }

    /** One byte; the client shows its notice (string 0x293c) only for 0, so 0 is taken as "not activated" */
    public static OutPacket activationResult(boolean success) {
        OutPacket outPacket = new OutPacket(OutHeader.HEXA_MATRIX_ACTIVATION_RESULT);
        outPacket.encodeByte(success);
        return outPacket;
    }

    public static OutPacket itemUseResult(SolErdaItemUseResult result, int energy) {
        OutPacket outPacket = new OutPacket(OutHeader.HEXA_MATRIX_ITEM_USE_RESULT);
        result.encode(outPacket, energy);
        return outPacket;
    }

    public static OutPacket skillUpdate(Char chr) {
        return skillUpdate(HexaModule.jobSkills(chr), false);
    }

    /**
     * {@code announceDeactivated}: the client then names each node it finds deactivated (string 0x403f, 272
     * 0x145f78b80); GMS sets it with the 6th job advancement.
     */
    public static OutPacket skillUpdate(List<HexaSkill> skills, boolean announceDeactivated) {
        OutPacket outPacket = new OutPacket(OutHeader.HEXA_SKILL_UPDATE);
        HexaModule.encodeSkills(skills, outPacket);
        outPacket.encodeByte(announceDeactivated);
        return outPacket;
    }

    public static OutPacket statUpdate(Char chr) {
        OutPacket outPacket = new OutPacket(OutHeader.HEXA_STAT_UPDATE);
        HexaModule.encodeStats(chr, outPacket);
        return outPacket;
    }

    /** The cost tables the HEXA Matrix window shows */
    public static OutPacket matrixInformation() {
        OutPacket outPacket = new OutPacket(OutHeader.HEXA_MATRIX_INFORMATION);
        int[] types = HexaConstants.NODE_TYPES;
        outPacket.encodeInt(types.length);
        for (int type : types) {
            outPacket.encodeInt(type);
            outPacket.encodeInt(HexaConstants.getActivateSolErda(type));
            outPacket.encodeInt(HexaConstants.getActivateFragments(type));
        }
        outPacket.encodeInt(types.length);
        for (int type : types) {
            outPacket.encodeInt(type);
            int levels = HexaConstants.getMaxNodeLevel(type) - 1;
            outPacket.encodeInt(levels);
            for (int level = 1; level <= levels; level++) {
                outPacket.encodeInt(level);
                outPacket.encodeInt(HexaConstants.getUpgradeSolErda(type, level));
                outPacket.encodeInt(HexaConstants.getUpgradeFragments(type, level));
            }
        }
        // the same two tables keyed by node subType; a subType node uses these instead of its type's rows
        int[] subTypes = HexaConstants.NODE_SUB_TYPES;
        outPacket.encodeInt(subTypes.length);
        for (int subType : subTypes) {
            outPacket.encodeInt(subType);
            outPacket.encodeInt(HexaConstants.getActivateSolErda(0, subType));
            outPacket.encodeInt(HexaConstants.getActivateFragments(0, subType));
        }
        outPacket.encodeInt(subTypes.length);
        for (int subType : subTypes) {
            outPacket.encodeInt(subType);
            int levels = HexaConstants.getSubTypeMaxLevel(subType) - 1;
            outPacket.encodeInt(levels);
            for (int level = 1; level <= levels; level++) {
                outPacket.encodeInt(level);
                outPacket.encodeInt(HexaConstants.getUpgradeSolErda(0, subType, level));
                outPacket.encodeInt(HexaConstants.getUpgradeFragments(0, subType, level));
            }
        }
        outPacket.encodeInt(HexaConstants.STAT_CORE_UNLOCK.length);
        for (int[] core : HexaConstants.STAT_CORE_UNLOCK) {
            outPacket.encodeInt(core[0]);
            outPacket.encodeInt(core[1]);
            outPacket.encodeInt(0); // between the Sol Erda and the fragments (meaning not mapped)
            outPacket.encodeInt(core[2]);
            outPacket.encodeInt(HexaConstants.STAT_UPGRADE_SOL_ERDA.length);
            for (int level = 0; level < HexaConstants.STAT_UPGRADE_SOL_ERDA.length; level++) {
                outPacket.encodeInt(level);
                outPacket.encodeInt(HexaConstants.STAT_UPGRADE_SOL_ERDA[level]);
                outPacket.encodeInt(0); // between the Sol Erda and the fragments (meaning not mapped)
                outPacket.encodeInt(HexaConstants.STAT_UPGRADE_FRAGMENTS[level]);
            }
            outPacket.encodeInt(HexaConstants.STAT_MAIN_WEIGHT.length);
            for (int level = 0; level < HexaConstants.STAT_MAIN_WEIGHT.length; level++) {
                outPacket.encodeInt(level);
                outPacket.encodeLong(Double.doubleToRawLongBits(HexaConstants.STAT_MAIN_WEIGHT[level]));
            }
            // the meso per stat change: the core's own from level 10, the shared one for every level
            outPacket.encodeInt(STAT_TABLE_LAST_LEVEL - STAT_CHANGE_PAID_LEVEL + 1);
            for (int level = STAT_CHANGE_PAID_LEVEL; level <= STAT_TABLE_LAST_LEVEL; level++) {
                outPacket.encodeInt(level);
                outPacket.encodeLong(core[3] * 1_000_000L);
            }
            outPacket.encodeInt(STAT_TABLE_LAST_LEVEL + 1);
            for (int level = 0; level <= STAT_TABLE_LAST_LEVEL; level++) {
                outPacket.encodeInt(level);
                outPacket.encodeLong(HexaConstants.STAT_CHANGE_MESO_0_TO_30);
            }
        }
        outPacket.encodeInt(HexaConstants.SOL_ERDA_FRAGMENTS.length);
        for (int fragment : HexaConstants.SOL_ERDA_FRAGMENTS) {
            outPacket.encodeInt(fragment);
        }
        return outPacket;
    }

    public static OutPacket erdaConversion(HexaErdaConversion conversion) {
        OutPacket outPacket = new OutPacket(OutHeader.HEXA_SKILL_ERDA_CONVERSION);
        conversion.encode(outPacket);
        return outPacket;
    }
}
