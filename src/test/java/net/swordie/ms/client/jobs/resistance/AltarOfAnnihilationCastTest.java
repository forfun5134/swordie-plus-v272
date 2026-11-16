package net.swordie.ms.client.jobs.resistance;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.SkillStat;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.client.character.skills.info.SkillUseInfo;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.enums.BaseStat;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.life.Summon;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.util.Position;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.Foothold;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.MockedStatic;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mockStatic;

/** Altar of Annihilation as v272's Skill.wz 40002.img 400021047 has it: no y charge, so every cast summons an altar. */
public class AltarOfAnnihilationCastTest {

    private static final int SLV = 30;
    private static final short ALTAR_X = 120;
    private static final short ALTAR_Y = -40;

    private final List<Summon> spawned = new ArrayList<>();
    private MockedStatic<SkillData> skillData;
    private Char chr;
    private BattleMage battleMage;

    @Before
    public void aBattleMageWithAltar() {
        SkillInfo altarInfo = new SkillInfo();
        altarInfo.setSkillId(BattleMage.ALTAR_OF_ANNIHILATION);
        altarInfo.addSkillStatInfo(SkillStat.time, "40");
        altarInfo.addSkillStatInfo(SkillStat.x, "19");
        altarInfo.addSkillStatInfo(SkillStat.s, "16");
        skillData = mockStatic(SkillData.class);
        skillData.when(() -> SkillData.getSkillInfoById(anyInt())).thenReturn(new SkillInfo());
        skillData.when(() -> SkillData.getSkillInfoById(BattleMage.ALTAR_OF_ANNIHILATION)).thenReturn(altarInfo);
        skillData.when(() -> SkillData.getSkillDeepCopyById(BattleMage.ALTAR_OF_ANNIHILATION)).thenAnswer(i -> altar());
        chr = new Char() {
            @Override
            public void write(OutPacket outPacket) {
            }

            @Override
            public int getTotalStat(BaseStat stat) {
                return 0;
            }
        };
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.setQuestManager(new QuestManager(chr));
        chr.setPosition(new Position());
        chr.setSkills(new HashSet<>());
        chr.getSkills().add(altar());
        Field field = new Field(993217531) {
            @Override
            public void spawnSummonAndRemoveOld(Summon summon) {
                spawned.add(summon);
            }

            @Override
            public void broadcastPacket(OutPacket outPacket) {
            }

            @Override
            public Foothold findFootHoldBelow(Position position) {
                return null;
            }
        };
        chr.setField(field);
        battleMage = new BattleMage(chr);
    }

    private static Skill altar() {
        Skill altar = new Skill();
        altar.setSkillId(BattleMage.ALTAR_OF_ANNIHILATION);
        altar.setCurrentLevel(SLV);
        return altar;
    }

    @After
    public void releaseSkillData() {
        skillData.close();
    }

    private void cast() {
        OutPacket position = new OutPacket();
        position.encodeShort(ALTAR_X);
        position.encodeShort(ALTAR_Y);
        battleMage.handleSkill(chr, chr.getTemporaryStatManager(), BattleMage.ALTAR_OF_ANNIHILATION, SLV,
                new InPacket(position.getData()), new SkillUseInfo());
    }

    @Test
    public void everyCastSummonsAnAltarWhereTheClientAsked() {
        cast();
        cast();
        assertEquals(2, spawned.size());
        Summon altar = spawned.get(1);
        assertEquals(BattleMage.ALTAR_OF_ANNIHILATION, altar.getSkillID());
        assertEquals(new Position(ALTAR_X, ALTAR_Y), altar.getPosition());
    }
}
