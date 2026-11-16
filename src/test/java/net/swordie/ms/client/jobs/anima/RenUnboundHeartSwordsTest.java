package net.swordie.ms.client.jobs.anima;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.atom.secondatom.SecondAtom;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.util.Position;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import java.util.List;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Blade of the Unbound Heart's twelve swords start at the angles of the skill's SecondAtom data (0, 30 .. 330) when Ren
 * faces right and at the negated angles when she faces left: 272 End Bosses.txt, 44 casts, the cast's facing byte 1 gave
 * 0, -30 .. -330 29 times of 29 (18:36:25.392), 0 gave 0, 30 .. 330 15 times of 15 (18:36:38.779).
 */
public class RenUnboundHeartSwordsTest {

    private static final int SWORDS = 12;
    private static final int STEP = 30;

    private Char chr;
    private Ren ren;
    private SkillInfo si;

    @Before
    public void aRen() {
        GameDataAssume.skills();
        chr = mock(Char.class);
        when(chr.getPosition()).thenReturn(new Position(0, 0));
        ren = new Ren(chr);
        si = SkillData.getSkillInfoById(Ren.BLADE_OF_THE_UNBOUND_HEART);
    }

    private List<Integer> rotations() {
        return ren.unboundHeartSwords(si).stream().map(SecondAtom::getRotate).toList();
    }

    @Test
    public void facingRightTheSwordsTakeTheDataAngles() {
        when(chr.isLeft()).thenReturn(false);
        List<Integer> rotations = rotations();
        Assert.assertEquals(SWORDS, rotations.size());
        for (int i = 0; i < SWORDS; i++) {
            Assert.assertEquals(i * STEP, (int) rotations.get(i));
        }
    }

    @Test
    public void facingLeftTheSwordsTakeTheNegatedAngles() {
        when(chr.isLeft()).thenReturn(true);
        List<Integer> rotations = rotations();
        Assert.assertEquals(SWORDS, rotations.size());
        for (int i = 0; i < SWORDS; i++) {
            Assert.assertEquals(-i * STEP, (int) rotations.get(i));
        }
    }
}
