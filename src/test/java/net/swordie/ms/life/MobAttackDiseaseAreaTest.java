package net.swordie.ms.life;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.constants.BossConstants;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.life.mob.skill.MobSkill;
import net.swordie.ms.life.mob.skill.MobSkillID;
import net.swordie.ms.life.mob.skill.MobSkillModule;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.loaders.containerclasses.MobInfo;
import net.swordie.ms.loaders.containerclasses.MobSkillInfo;
import net.swordie.ms.world.field.Field;
import org.junit.Test;
import org.mockito.MockedStatic;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.when;

/**
 * Chaos Vellum's ground attacks (Mob.wz v272 8930000 info/attack/13-15: disease 131 level 17) leave the poison areas
 * GMS sends as AFFECTED_AREA_CREATED skill 131 slv 17 owned by Vellum. Vellum has
 * no skill 131 of his own, so stepping in must poison through the attack that left the area.
 */
public class MobAttackDiseaseAreaTest {

    private static final int VELLUM_OID = 0x7FB16C;
    private static final int POISON_LEVEL = 17;
    private static final int POISON_ATTACK = 13;
    private static final int STUN_ATTACK = 6;
    private static final int STUN_LEVEL = 43;

    @Test
    public void attackDiseaseAreaAppliesTheAttack() {
        MobInfo info = new MobInfo(BossConstants.VELLUM_CHAOS);
        MobSkill stun = attack(STUN_ATTACK, MobSkillID.Stun.getVal(), STUN_LEVEL);
        MobSkill poison = attack(POISON_ATTACK, MobSkillID.AreaPoison.getVal(), POISON_LEVEL);
        info.getAttacks().add(stun);
        info.getAttacks().add(poison);
        Mob vellum = new Mob(BossConstants.VELLUM_CHAOS) {
            @Override
            public MobInfo getMobInfo() {
                return info;
            }
        };
        Field field = mock(Field.class);
        when(field.getLifeByObjectID(VELLUM_OID)).thenReturn(vellum);
        Char chr = mock(Char.class);
        when(chr.getTemporaryStatManager()).thenReturn(mock(TemporaryStatManager.class));

        AffectedArea aa = new AffectedArea(0);
        aa.setField(field);
        aa.setAaType((byte) 1);
        aa.setMobOwnerOID(VELLUM_OID);
        aa.setMobOwnerTID(BossConstants.VELLUM_CHAOS);
        aa.setSkillID(MobSkillID.AreaPoison.getVal());
        aa.setSlv(POISON_LEVEL);

        MobSkillInfo msi = new MobSkillInfo();
        msi.setSkillId((short) MobSkillID.AreaPoison.getVal());
        msi.setLevel((short) POISON_LEVEL);
        try (MockedStatic<SkillData> skillData = mockStatic(SkillData.class);
             MockedStatic<MobSkillModule> module = mockStatic(MobSkillModule.class)) {
            skillData.when(() -> SkillData.getMobSkillInfoByIdAndLevel(MobSkillID.AreaPoison.getVal(), POISON_LEVEL))
                    .thenReturn(msi);
            aa.handleCharInside(chr);
            module.verify(() -> MobSkillModule.applyEffect(chr, poison));
            module.verify(() -> MobSkillModule.applyEffect(chr, stun), never());
            module.verify(() -> MobSkillModule.applyEffect(any(Char.class), any(MobSkill.class)));
        }
    }

    private static MobSkill attack(int idx, int disease, int level) {
        MobSkill ms = new MobSkill();
        ms.setSkillIdx(idx);
        ms.setDisease(disease);
        ms.setLevel(level);
        return ms;
    }
}
