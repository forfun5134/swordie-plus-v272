package net.swordie.ms.client.jobs.adventurer.magician;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.SkillStat;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.life.AffectedArea;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.util.Position;
import net.swordie.ms.util.Rect;
import net.swordie.ms.world.field.Field;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.MockedStatic;

import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Frost Ark is an affected area the client draws and shocks through (Skill.wz v272 40002.img 400021002: time 20, lt -240,-605, rb 240,20). */
public class FrostArkAreaTest {

    private static final int SLV = 1;
    private static final int X = 300;
    private static final int Y = -100;
    private static final int TIME_SECONDS = 20;
    private static final int TIME_MS = 20000;
    private static final Rect WZ_RECT = new Rect(-240, -605, 240, 20);

    private MockedStatic<SkillData> skillData;
    private Field field;
    private Char chr;

    @Before
    public void setUp() {
        SkillInfo si = new SkillInfo();
        si.setSkillId(IceLightning.FROST_ARK);
        si.addSkillStatInfo(SkillStat.time, String.valueOf(TIME_SECONDS));
        si.addRect(WZ_RECT);
        skillData = mockStatic(SkillData.class);
        skillData.when(() -> SkillData.getSkillInfoById(IceLightning.FROST_ARK)).thenReturn(si);
        field = mock(Field.class);
        chr = mock(Char.class);
        when(chr.getField()).thenReturn(field);
        when(chr.getPosition()).thenReturn(new Position(X, Y));
    }

    @After
    public void tearDown() {
        skillData.close();
    }

    @Test
    public void castSpawnsTheArkAroundTheCaster() {
        AffectedArea aa = IceLightning.spawnFrostArk(chr, SLV);
        verify(field).spawnAffectedAreaAndRemoveOld(aa);
        assertEquals(IceLightning.FROST_ARK, aa.getSkillID());
        assertEquals(SLV, aa.getSlv());
        assertEquals(TIME_MS, aa.getDuration());
        assertEquals(X + WZ_RECT.getLeft(), aa.getRect().getLeft());
        assertEquals(Y + WZ_RECT.getTop(), aa.getRect().getTop());
        assertEquals(X + WZ_RECT.getRight(), aa.getRect().getRight());
        assertEquals(Y + WZ_RECT.getBottom(), aa.getRect().getBottom());
    }
}
