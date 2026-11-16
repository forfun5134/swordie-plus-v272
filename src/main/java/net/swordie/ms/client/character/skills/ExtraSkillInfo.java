package net.swordie.ms.client.character.skills;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.util.Position;

import java.util.List;

/**
 * Created on 22/01/2021.
 *
 * @author Asura
 */
public class ExtraSkillInfo {
    /**
     *  Used for RegisterExtraSkill Packet.
     *
     */
    public int extraSkillId;
    public Position position;
    public boolean left;
    public int delay;
    public int unk;
    public boolean facingless;
    public List<Integer> targetMobIds = List.of();
    /** The skill's extraSkillInfo entry (Skill.wz) the client takes this one's delay from; -1 for none. */
    public int dataIndex = -1;
    /** The summon that performs this one (GMS: the vassal an Edict of Lethe commands); 0 for none. */
    public int summonObjectId;
    public int wave;
    /** GMS: the running number of the enhanced bat whose hit registers this one; 0 for the others. */
    public int sequence;

    public ExtraSkillInfo() {
    }

    public ExtraSkillInfo(Char chr, int extraSkillId) {
        this.extraSkillId = extraSkillId;
        this.position = chr.getPosition();
    }

    /** An extra skill the client places itself: no position, no facing. */
    public static ExtraSkillInfo unplaced(int extraSkillId) {
        ExtraSkillInfo info = new ExtraSkillInfo(extraSkillId, new Position(0, 0), false, 0, 1);
        info.facingless = true;
        return info;
    }

    public ExtraSkillInfo bySummon(int objectId) {
        summonObjectId = objectId;
        return this;
    }

    public ExtraSkillInfo withoutFacing() {
        facingless = true;
        return this;
    }

    public ExtraSkillInfo inWave(int wave) {
        this.wave = wave;
        return this;
    }

    public ExtraSkillInfo withDataIndex(int index) {
        dataIndex = index;
        return this;
    }

    /** An extra skill the client aims at the given enemies. */
    public ExtraSkillInfo withTargets(List<Integer> mobIds) {
        targetMobIds = mobIds;
        return this;
    }

    public ExtraSkillInfo(int extraSkillId, Position position, boolean left, int delay, int unk) {
        this.extraSkillId = extraSkillId;
        this.position = position;
        this.left = left;
        this.delay = delay;
        this.unk = unk;
    }
}
