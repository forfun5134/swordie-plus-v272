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
    private static final int EREL_LIGHT_SLOT_0 = 9961465;
    private static final int EREL_LIGHT_SLOTS_1_2 = 9961480;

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
    /** GMS v272, Erel Light 18:54:30.278-.279: slots 1 and 2 hold familiars of one template, and each attacks as itself. */
    @Test
    public void theSlotTellsTwoSummonedFamiliarsOfOneTemplateApart() {
        Char chr = WorldTestUtil.player(WorldType.Normal);
        var fcm = chr.getFamiliarCodexManager();
        var first = familiar(chr, 4985, EREL_LIGHT_SLOT_0);
        var second = familiar(chr, 2041, EREL_LIGHT_SLOTS_1_2);
        var third = familiar(chr, 133, EREL_LIGHT_SLOTS_1_2);
        fcm.setFamiliars(new LinkedHashSet<>(List.of(first, second, third)));
        fcm.setActiveFamiliars(new int[]{4985, 2041, 133});
        fcm.setFamiliarsSummoned(true);
        fcm.getActiveFamiliarsToSummon();

        assertSame(first, fcm.getSummonedFamiliar(0, EREL_LIGHT_SLOT_0));
        assertSame(second, fcm.getSummonedFamiliar(1, EREL_LIGHT_SLOTS_1_2));
        assertSame(third, fcm.getSummonedFamiliar(2, EREL_LIGHT_SLOTS_1_2));
    }

    @Test
    public void aSlotOfAnotherTemplateFallsBackToTheSummonedFamiliarOfTheTemplate() {
        Char chr = WorldTestUtil.player(WorldType.Normal);
        var fcm = chr.getFamiliarCodexManager();
        var spare = familiar(chr, 1, SNAIL);
        var other = familiar(chr, 2, EREL_LIGHT_SLOT_0);
        var summoned = familiar(chr, 3, SNAIL);
        fcm.setFamiliars(new LinkedHashSet<>(List.of(spare, other, summoned)));
        fcm.setActiveFamiliars(new int[]{2, 3, 0});
        fcm.setFamiliarsSummoned(true);
        fcm.getActiveFamiliarsToSummon();

        assertSame(summoned, fcm.getSummonedFamiliar(0, SNAIL));
        assertSame(summoned, fcm.getSummonedFamiliar(-1, SNAIL));
        assertSame(summoned, fcm.getSummonedFamiliar(7, SNAIL));
        assertNull(fcm.getSummonedFamiliar(0, EREL_LIGHT_SLOTS_1_2));
    }

    @Test
    public void noSlotAnswersWhileNoneIsSummoned() {
        Char chr = WorldTestUtil.player(WorldType.Normal);
        var fcm = chr.getFamiliarCodexManager();
        var summoned = familiar(chr, 2, SNAIL);
        fcm.setFamiliars(new LinkedHashSet<>(List.of(summoned)));
        fcm.setActiveFamiliars(new int[]{2, 0, 0});
        fcm.getActiveFamiliarsToSummon();

        assertNull(fcm.getSummonedFamiliar(0, SNAIL));
    }
}
