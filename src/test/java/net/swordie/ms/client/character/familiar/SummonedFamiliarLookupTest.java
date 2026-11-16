package net.swordie.ms.client.character.familiar;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.life.Familiar;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.world.WorldType;
import org.junit.Rule;
import org.junit.Test;

import java.util.LinkedHashSet;
import java.util.List;

import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

/** A familiar attack names the familiar's template, and the codex can hold several familiars of one template. */
public class SummonedFamiliarLookupTest {

    private static final int SNAIL = 9960000;

    @Rule
    public StandInDatabase db = new StandInDatabase();

    private static Familiar familiar(Char chr, int id, int template) {
        var f = new Familiar();
        f.setId(id);
        f.setFamiliarID(template);
        f.setChr(chr);
        f.setOptions(new int[]{0, 0});
        return f;
    }

    @Test
    public void theSummonedCopyAttacksWhenTheCodexHoldsAnotherOfTheSameTemplate() {
        Char chr = WorldTestUtil.player(WorldType.Normal);
        var fcm = chr.getFamiliarCodexManager();
        var spare = familiar(chr, 1, SNAIL);
        var summoned = familiar(chr, 2, SNAIL);
        fcm.setFamiliars(new LinkedHashSet<>(List.of(spare, summoned)));
        fcm.setActiveFamiliars(new int[]{2, 0, 0});
        fcm.setFamiliarsSummoned(true);
        fcm.getActiveFamiliarsToSummon();

        assertSame(summoned, fcm.getSummonedFamiliarByTemplateId(SNAIL));
    }

    @Test
    public void noFamiliarAttacksWhileNoneIsSummoned() {
        Char chr = WorldTestUtil.player(WorldType.Normal);
        var fcm = chr.getFamiliarCodexManager();
        var summoned = familiar(chr, 2, SNAIL);
        fcm.setFamiliars(new LinkedHashSet<>(List.of(summoned)));
        fcm.setActiveFamiliars(new int[]{2, 0, 0});
        fcm.getActiveFamiliarsToSummon();

        assertNull(fcm.getSummonedFamiliarByTemplateId(SNAIL));
    }
}
