package net.swordie.ms.life.mob.skill;

import net.swordie.ms.connection.Encodable;
import net.swordie.ms.connection.OutPacket;

public class MobCastingBarSkill implements Encodable {

    private MobCastingBarSkillType type;
    private int gaugeType;
    private int castingTime;
    private boolean reverseGauge;
    private boolean showUi;
    private boolean success;
    private int action;
    private int skillId;
    private int forcedAttackIdx;
    private int slv;
    private int reduceAmount;

    public MobCastingBarSkill(MobCastingBarSkillType type) {
        this.type = type;
    }

    @Override
    public void encode(OutPacket outPacket) {
        outPacket.encodeByte(type.ordinal());
        switch (type) {
            case Start:
                outPacket.encodeInt(gaugeType);
                outPacket.encodeInt(castingTime);
                outPacket.encodeByte(reverseGauge);
                outPacket.encodeByte(showUi);
                outPacket.encodeByte(0); // ignored
                break;
            case End:
                outPacket.encodeByte(success);
                outPacket.encodeInt(action);
                if (isSkillAction(action)) {
                    outPacket.encodeInt(skillId);
                    outPacket.encodeInt(slv);
                } else if (isAttackAction(action)) {
                    outPacket.encodeInt(forcedAttackIdx);
                }
                break;
            case During:
                outPacket.encodeByte(success);
                if (!success) {
                    outPacket.encodeInt(action);
                    if (isSkillAction(action)) {
                        outPacket.encodeInt(skillId);
                        outPacket.encodeInt(slv);
                    }
                }
                break;
            case Reduce:
                outPacket.encodeInt(reduceAmount);
                break;
        }
    }

    /** The client reads a skill id and level after mob actions 30-46 (skill1 to skill17). */
    static boolean isSkillAction(int action) {
        return Integer.compareUnsigned(action - 30, 17) < 0;
    }

    /** The client reads an attack index after mob actions 13-29 (attack1 to attack17). */
    static boolean isAttackAction(int action) {
        return Integer.compareUnsigned(action - 13, 17) < 0;
    }

    public static MobCastingBarSkill start(int gaugeType, int castingTime, boolean reverseGauge, boolean showUi) {
        var mcbs = new MobCastingBarSkill(MobCastingBarSkillType.Start);

        mcbs.gaugeType = gaugeType;
        mcbs.castingTime = castingTime;
        mcbs.reverseGauge = reverseGauge;
        mcbs.showUi = showUi;

        return mcbs;
    }

    public static MobCastingBarSkill during(boolean success, int action, int skillId, int slv) {
        var mcbs = new MobCastingBarSkill(MobCastingBarSkillType.During);

        mcbs.success = success;
        mcbs.action = action;
        mcbs.skillId = skillId;
        mcbs.slv = slv;

        return mcbs;
    }

    public static MobCastingBarSkill end(boolean success, int action, int skillId, int slv, int forcedAttackIdx) {
        var mcbs = new MobCastingBarSkill(MobCastingBarSkillType.End);

        mcbs.success = success;
        mcbs.action = action;
        mcbs.skillId = skillId;
        mcbs.slv = slv;
        mcbs.forcedAttackIdx = forcedAttackIdx;

        return mcbs;
    }

    public static MobCastingBarSkill reduce(int reduceAmount) {
        var mcbs = new MobCastingBarSkill(MobCastingBarSkillType.Reduce);

        mcbs.reduceAmount = reduceAmount;

        return mcbs;
    }

    public enum MobCastingBarSkillType {
        Start,
        End,
        During,
        Reduce,
    }
}
