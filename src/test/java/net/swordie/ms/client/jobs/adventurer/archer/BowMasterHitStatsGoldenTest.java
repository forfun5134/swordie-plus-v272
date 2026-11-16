package net.swordie.ms.client.jobs.adventurer.archer;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.Effect;
import net.swordie.ms.connection.packet.UserPacket;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.field.FieldPacket;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;

/** The stat, effect and final attack packets of a Bowmaster hit against GMS bytes. */
public class BowMasterHitStatsGoldenTest {

    private static final int OPCODE_BYTES = 2;
    private static final int FOCUSED_FURY_LEVEL_TIME_MS = 90000;

    private static String body(OutPacket packet) {
        byte[] data = packet.getData();
        StringBuilder sb = new StringBuilder();
        for (int i = OPCODE_BYTES; i < data.length; i++) {
            sb.append(String.format("%02x", data[i] & 0xff));
        }
        return sb.toString();
    }

    @Test
    public void cartridgeFuryAndMortalBlowGoOutInOnePacket() {
        TemporaryStatManager tsm = new TemporaryStatManager(mock(Char.class));
        tsm.putCharacterStatValue(CharacterTemporaryStat.QuiverCatridge, new Option(2, BowMaster.QUIVER_CARTRIDGE, 0), true);
        tsm.putCharacterStatValue(CharacterTemporaryStat.BowMasterConcentration,
                new Option(1, BowMaster.FOCUSED_FURY, FOCUSED_FURY_LEVEL_TIME_MS / 1000), true);
        tsm.putCharacterStatValue(CharacterTemporaryStat.BowMasterMortalBlow, new Option(1, BowMaster.MORTAL_BLOW_BOW, 0), true);
        assertEquals(FURY_AND_MORTAL_BLOW, body(WvsContext.temporaryStatSet(tsm)));
    }

    @Test
    public void cartridgeEffectCarriesTheAttackSkillLevel() {
        Effect effect = Effect.skillSpecial(BowMaster.QUIVER_CARTRIDGE);
        effect.setArg2(20);
        assertEquals("0a51512f0014ffffffff", body(UserPacket.effect(effect)));
        effect.setArg2(30);
        assertEquals("0a51512f001effffffff", body(UserPacket.effect(effect)));
    }

    @Test
    public void onlyDirectSkillsCountForMortalBlow() {
        assertTrue(BowMaster.isDirectSkillAttack(BowMaster.ARROW_PLATTER));
        assertTrue(BowMaster.isDirectSkillAttack(3121015));
        assertTrue(BowMaster.isDirectSkillAttack(BowMaster.COVERING_FIRE));
        assertTrue(BowMaster.isDirectSkillAttack(BowMaster.INHUMAN_SPEED));
        assertFalse(BowMaster.isDirectSkillAttack(BowMaster.INHUMAN_SPEED_2));
        assertFalse(BowMaster.isDirectSkillAttack(BowMaster.ADVANCED_FINAL_ATTACK_BOW));
        assertFalse(BowMaster.isDirectSkillAttack(BowMaster.ENCHANTED_QUIVER_ATOM));
        assertFalse(BowMaster.isDirectSkillAttack(BowMaster.STORM_OF_ARROWS_AA));
        assertFalse(BowMaster.isDirectSkillAttack(BowMaster.QUIVER_BARRAGE_ATOM));
    }

    @Test
    public void stormZonesAndBarrageArrowsRefreshTheCartridgeStatButCartridgeArrowsDoNot() {
        assertTrue(BowMaster.refreshesQuiverStat(BowMaster.ARROW_PLATTER));
        assertTrue(BowMaster.refreshesQuiverStat(BowMaster.STORM_OF_ARROWS_AA));
        assertTrue(BowMaster.refreshesQuiverStat(BowMaster.QUIVER_BARRAGE_ATOM));
        assertFalse(BowMaster.refreshesQuiverStat(BowMaster.ENCHANTED_QUIVER_ATOM));
        assertFalse(BowMaster.refreshesQuiverStat(BowMaster.ADVANCED_FINAL_ATTACK_BOW));
    }

    @Test
    public void finalAttackIsAskedForByDirectSkillsAndInhumanSpeedOnly() {
        assertTrue(BowMaster.asksForFinalAttack(BowMaster.ARROW_PLATTER));
        assertTrue(BowMaster.asksForFinalAttack(BowMaster.INHUMAN_SPEED_2));
        assertFalse(BowMaster.asksForFinalAttack(BowMaster.ADVANCED_FINAL_ATTACK_BOW));
        assertFalse(BowMaster.asksForFinalAttack(BowMaster.ENCHANTED_QUIVER_ATOM));
        assertFalse(BowMaster.asksForFinalAttack(BowMaster.STORM_OF_ARROWS_AA));
        assertFalse(BowMaster.asksForFinalAttack(BowMaster.QUIVER_BARRAGE_ATOM));
    }

    @Test
    public void cartridgeEffectShowsOnAFinalAttackOrOnCartridgeStormAndBarrageHits() {
        assertTrue(BowMaster.showsCartridgeEffect(BowMaster.ARROW_PLATTER, true));
        assertFalse(BowMaster.showsCartridgeEffect(BowMaster.ARROW_PLATTER, false));
        assertTrue(BowMaster.showsCartridgeEffect(BowMaster.ENCHANTED_QUIVER_ATOM, false));
        assertTrue(BowMaster.showsCartridgeEffect(BowMaster.STORM_OF_ARROWS_AA, false));
        assertTrue(BowMaster.showsCartridgeEffect(BowMaster.QUIVER_BARRAGE_ATOM, false));
    }

    @Test
    public void missedFinalAttackRequestNamesOnlyTheAttack() {
        String body = body(FieldPacket.finalAttackRequest(null, 3121015, 0, List.of()));
        assertEquals("0000000077" + "9f2f00" + "00000000" + "00000000" + "00000000", body.substring(8));
    }

    @Test
    public void focusedFuryStepsOncePerIntervalAndStopsAtOneHundred() {
        assertFalse(BowMaster.focusedFuryReady(1299, 1000, 300));
        assertTrue(BowMaster.focusedFuryReady(1300, 1000, 300));
        assertEquals(1, BowMaster.nextFocusedFury(0));
        assertEquals(100, BowMaster.nextFocusedFury(99));
        assertEquals(100, BowMaster.nextFocusedFury(100));
    }

    private static final String FURY_AND_MORTAL_BLOW = "000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000"
            + "000000000000000000000000000000000000000000000000000810000000000000000000001000000000000000000000"
            + "000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000"
            + "000000000000000000000000000000000200000051512f0000000000010000007c742f00905f01000100000071742f00"
            + "00000000000000000000000000000000000000000000000000000101000000000003ffffffff";
}
