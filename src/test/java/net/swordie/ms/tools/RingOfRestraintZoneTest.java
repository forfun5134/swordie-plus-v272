package net.swordie.ms.tools;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.info.SkillUseInfo;
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat;
import net.swordie.ms.client.jobs.common.OzSkillHandler;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.life.AffectedArea;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.util.Position;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.fieldownership.FieldOwnershipManager;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.IndieBuffIcon;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.IndieFloating;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.IndieMADR;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.IndiePADR;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNotSame;

/**
 * Ring of Restraint (Skill.wz 800014.img 80001455): as on GMS the zone stays for its time when the caster walks out
 * of it, the attack bonus is there only while they stand inside, and a recast moves the zone to the caster.
 */
public class RingOfRestraintZoneTest {

    private static final int FIELD_ID = 100000000;
    private static final int LEVEL = 260;
    private static final int SLV = 4;
    /** Far outside the zone's lt -320 / rb 320 sides. */
    private static final Position OUTSIDE = new Position(2000, 0);
    private static final Position START = new Position(0, 0);

    private Char chr;
    private Field field;

    @Before
    public void aCharacterInAField() {
        GameDataAssume.skills();
        field = new Field(FIELD_ID);
        field.setFieldOwnershipManager(new FieldOwnershipManager(field));
        chr = CastHarness.newChar(1, LEVEL, new ArrayList<>(), "SELF");
        chr.setField(field);
        chr.setJob(JobConstants.JobEnum.NIGHT_WALKER_4.getJobId());
        chr.initBaseStats();
        field.getChars().add(chr);
        chr.setPosition(START);
    }

    private void cast() {
        new OzSkillHandler(chr).handleSkill(chr, chr.getTemporaryStatManager(), OzSkillHandler.RING_OF_RESTRAINT,
                SLV, null, new SkillUseInfo());
    }

    private void moveTo(Position position) {
        chr.setPosition(position);
        field.checkCharInAffectedAreas(chr);
    }

    private List<AffectedArea> zones() {
        return field.getAffectedAreas().stream()
                .filter(aa -> aa.getSkillID() == OzSkillHandler.RING_OF_RESTRAINT).toList();
    }

    private boolean hasBonus() {
        var tsm = chr.getTemporaryStatManager();
        boolean pad = tsm.getOptByCTSAndSkill(IndiePADR, OzSkillHandler.RING_OF_RESTRAINT) != null;
        boolean mad = tsm.getOptByCTSAndSkill(IndieMADR, OzSkillHandler.RING_OF_RESTRAINT) != null;
        assertEquals("attack and magic attack go together", pad, mad);
        return pad;
    }

    @Test
    public void theZoneStaysWhenTheCasterWalksOutAndOnlyGivesTheBonusInside() {
        cast();
        assertEquals(1, zones().size());
        assertEquals(true, hasBonus());

        moveTo(OUTSIDE);
        assertEquals("the zone stays", 1, zones().size());
        assertEquals("no bonus outside", false, hasBonus());

        moveTo(START);
        assertEquals(1, zones().size());
        assertEquals("the bonus is back inside", true, hasBonus());
    }

    @Test
    public void aRecastMovesTheZoneToTheCaster() {
        cast();
        AffectedArea first = zones().get(0);
        moveTo(OUTSIDE);

        cast();
        List<AffectedArea> zones = zones();
        assertEquals("one zone, not two", 1, zones.size());
        AffectedArea moved = zones.get(0);
        assertEquals(OUTSIDE.getX(), moved.getPosition().getX());
        assertEquals(OUTSIDE.getY(), moved.getPosition().getY());
        assertNotSame("the old zone is gone", first, moved);
        assertNotNull(moved.getRect());
        assertEquals("the caster stands in the moved zone", true, hasBonus());

        moveTo(START);
        assertEquals("the zone did not follow back", 1, zones().size());
        assertEquals("no bonus where the old zone was", false, hasBonus());
    }

    /** How far the tests move the zone's clock back: past the zone's recast gap (Skill.wz dummyStr, 1 s). */
    private static final long AGED_MS = 5000;

    private void ageZone(AffectedArea zone) {
        zone.setExpireAtMs(zone.getExpireAtMs() - AGED_MS);
    }

    @Test
    public void aPressWhileTheZoneIsUpIsARecastOnceTheGapHasPassed() {
        assertFalse("no zone yet: a first cast", OzSkillHandler.isRestraintRecast(chr, OzSkillHandler.RING_OF_RESTRAINT));
        cast();
        assertFalse("right after the cast: within the gap", OzSkillHandler.isRestraintRecast(chr, OzSkillHandler.RING_OF_RESTRAINT));
        ageZone(zones().get(0));
        assertTrue(OzSkillHandler.isRestraintRecast(chr, OzSkillHandler.RING_OF_RESTRAINT));
        assertFalse("another ring is no recast", OzSkillHandler.isRestraintRecast(chr, OzSkillHandler.ULTIMATUM_RING));
    }

    @Test
    public void aRecastKeepsTheZonesRemainingTimeAndItsIcon() {
        cast();
        AffectedArea first = zones().get(0);
        assertEquals(15000, first.getDuration());
        ageZone(first);
        var icon = chr.getTemporaryStatManager().getOptByCTSAndSkill(IndieBuffIcon, OzSkillHandler.RESTRAINT_ZONE_ICON);
        moveTo(OUTSIDE);

        cast();
        AffectedArea moved = zones().get(0);
        assertTrue("the moved zone has what was left: " + moved.getDuration(),
                moved.getDuration() <= 15000 - AGED_MS && moved.getDuration() > 0);
        assertTrue(Math.abs(moved.getExpireAtMs() - first.getExpireAtMs()) < 1000);
        assertTrue("the icon is not put again", icon == chr.getTemporaryStatManager()
                .getOptByCTSAndSkill(IndieBuffIcon, OzSkillHandler.RESTRAINT_ZONE_ICON));
    }

    @Test
    public void theCasterGetsABuffIconCountingDownTheZonesTimeAndTheBonusCarriesIt() {
        cast();
        var tsm = chr.getTemporaryStatManager();
        for (var stat : new CharacterTemporaryStat[]{
                IndieBuffIcon,
                IndieFloating}) {
            var icon = tsm.getOptByCTSAndSkill(stat, OzSkillHandler.RESTRAINT_ZONE_ICON);
            assertNotNull(stat + " for the zone's icon skill", icon);
            assertEquals(stat + " counts the zone's 15 s", 15000, icon.tOption);
        }
        assertEquals(15000, tsm.getOptByCTSAndSkill(IndiePADR, OzSkillHandler.RING_OF_RESTRAINT).tOption);
        assertEquals(15000, tsm.getOptByCTSAndSkill(IndieMADR, OzSkillHandler.RING_OF_RESTRAINT).tOption);

        moveTo(OUTSIDE);
        assertEquals("no bonus outside, still", false, hasBonus());
        moveTo(START);
        assertEquals("the bonus carries its time again on stepping back in", 15000,
                tsm.getOptByCTSAndSkill(IndiePADR, OzSkillHandler.RING_OF_RESTRAINT).tOption);
    }
}
