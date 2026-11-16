package net.swordie.ms.client.character.info;

import net.swordie.ms.life.Life;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.life.mob.skill.MobSkill;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.loaders.containerclasses.MobSkillInfo;
import net.swordie.ms.util.Position;
import net.swordie.ms.world.field.Field;

/**
 * Created on 1/11/2018.
 */
public class HitInfo {
    public int hpDamage;
    /** The damage the client reported (it decides on its own whether the hit killed), before the server's changes. */
    public int clientHpDamage = -1;
    public int templateID;
    public int mobID;
    public int mpDamage;
    public int type = -1;
    public int blockSkillId;
    public int otherUserID;
    public boolean isCrit;
    public int action;
    public boolean isGuard;
    public int hitAction;
    public int specialEffectSkill; // mask: 0x1 if true, 0x2 if custom skillID. Default is 33110000 (jaguar boost)
    public int reflectDamage;
    public int userSkillID;
    public byte attackIdx;
    public int mobAttackId = -1; // attack id carried by a MobAttackObject hit
    public short obstacle;
    public byte elemAttr;

    public int damagedTime;
    public int mobIdForMissCheck;
    public boolean isLeft;
    public int reducedDamage;
    public byte reflect;
    public byte guard;
    public boolean powerGuard;
    public int reflectMobID;
    public Position hitPos;
    public Position userHitPos;
    public byte stance;
    public int stanceSkillID;
    public int cancelSkillID;
    public int reductionSkillID;
    public MobSkill mobAttackSkill;
    public int fixDamR;
    /** The client marks a hit of fixed damage (a share of max HP, Mob.wz fixedBodyAttackDamageR): never reduced. */
    public boolean fixedDamage;

    @Override
    public String toString() {
        return "HitInfo{" +
                "hpDamage=" + hpDamage +
                ", templateID=" + templateID +
                ", mobID=" + mobID +
                ", attackIdx=" + attackIdx +
                ", mpDamage=" + mpDamage +
                ", type=" + type +
                ", blockSkillId=" + blockSkillId +
                ", otherUserID=" + otherUserID +
                ", isCrit=" + isCrit +
                ", action=" + action +
                ", isGuard=" + isGuard +
                ", hitAction=" + hitAction +
                ", specialEffectSkill=" + specialEffectSkill +
                ", reflectDamage=" + reflectDamage +
                ", userSkillID=" + userSkillID +
                '}';
    }

    public void setMobAttackSkill(Field field) {
        if (mobID != 0 && (hpDamage > 0 || mpDamage > 0)) {
            Life life = field.getLifeByObjectID(mobID);
            if (life instanceof Mob) {
                var mob = (Mob) life;
                var mobInfo = mob.getMobInfo();
                MobSkill ms = null;
                if (attackIdx == -1 && mobInfo.getBodyDiseaseLevel() > 0) {
                    MobSkillInfo msi = SkillData.getMobSkillInfoByIdAndLevel(mobInfo.getBodyDisease(), mobInfo.getBodyDiseaseLevel());
                    if (msi != null) {
                        ms = new MobSkill();
                        ms.setDisease(mobInfo.getBodyDisease());
                        ms.setLevel(mobInfo.getBodyDiseaseLevel());
                    }
                } else {
                    ms = mob.getAttackById(mobAttackId >= 0 ? mobAttackId : attackIdx);
                }
                if (ms != null) {
                    fixDamR = ms.getFixDamR();
                }
                mobAttackSkill = ms;
            }
        }

    }
}
