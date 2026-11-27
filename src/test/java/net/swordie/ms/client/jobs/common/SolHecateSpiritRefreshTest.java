package net.swordie.ms.client.jobs.common;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.skills.SkillStat;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.enums.BaseStat;
import net.swordie.ms.enums.EnterType;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.life.Life;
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
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mockStatic;

/**
 * Wearing another Sol Hecate skin re-makes the spirit: the client reads the worn skin when the spirit first plays each
 * move and keeps it, so the spirit already out kept the old skin for some moves and showed the new one for others.
 */
public class SolHecateSpiritRefreshTest {

    private final List<OutPacket> broadcast = new ArrayList<>();
    private MockedStatic<SkillData> skillData;
    private Field field;
    private Char chr;

    @Before
    public void aCharacterOnAMap() {
        skillData = mockStatic(SkillData.class);
        skillData.when(() -> SkillData.getSkillInfoById(anyInt())).thenReturn(new SkillInfo());
        SkillInfo hecate = new SkillInfo();
        hecate.setSkillId(HexaSkillHandler.SOL_HECATE);
        hecate.setSummon(true);
        hecate.addSkillStatInfo(SkillStat.attackDelay, "3500");
        skillData.when(() -> SkillData.getSkillInfoById(HexaSkillHandler.SOL_HECATE)).thenReturn(hecate);

        chr = new Char() {
            @Override
            public void write(OutPacket outPacket) {
            }

            @Override
            public int getTotalStat(BaseStat stat) {
                return 100;
            }
        };
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.setQuestManager(new QuestManager(chr));
        chr.setPosition(new Position());
        chr.setSkills(new HashSet<>());
        chr.setSkillCoolTimes(new HashMap<>());
        field = new Field(100000000) {
            @Override
            public void broadcastPacket(OutPacket outPacket) {
                broadcast.add(outPacket);
            }

            @Override
            public void broadcastPacket(OutPacket outPacket, Char exceptChr) {
                broadcast.add(outPacket);
            }

            @Override
            public void spawnLife(Life life, Char onlyChar, EnterType enterType) {
                addLife(life);
                life.broadcastSpawnPacket(onlyChar, enterType);
            }

            @Override
            public Foothold findFootHoldBelow(Position position) {
                return null;
            }
        };
        chr.setField(field);
    }

    @After
    public void releaseStatics() {
        skillData.close();
    }

    private long sent(OutHeader header) {
        return broadcast.stream().filter(p -> p.getHeader() == header.getValue()).count();
    }

    @Test
    public void noSpiritOutNoneIsMade() {
        assertFalse(HexaSkillHandler.refreshHecateSpirit(chr));
        assertNull(HexaSkillHandler.hecateSpirit(chr));
        assertEquals(0, sent(OutHeader.SUMMONED_CREATED));
    }

    @Test
    public void theSpiritOutIsMadeAgain() {
        Summon first = Summon.getSummonByNoCTS(chr, HexaSkillHandler.SOL_HECATE, 1);
        first.setSummonTerm(0);
        field.spawnSummonAndRemoveOld(first);
        broadcast.clear();

        assertTrue(HexaSkillHandler.refreshHecateSpirit(chr));

        Summon now = HexaSkillHandler.hecateSpirit(chr);
        assertNotNull(now);
        assertNotEquals(first.getObjectId(), now.getObjectId());
        assertNull(field.getLifeByObjectID(first.getObjectId()));
        assertEquals(1, sent(OutHeader.SUMMONED_REMOVED));
        assertEquals(1, sent(OutHeader.SUMMONED_CREATED));
        assertEquals(0, now.getSummonTerm());
    }
}
