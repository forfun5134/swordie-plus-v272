package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.enums.AssistType;
import net.swordie.ms.enums.EnterType;
import net.swordie.ms.enums.MoveAbility;
import net.swordie.ms.life.Summon;
import net.swordie.ms.util.Position;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** SUMMONED_CREATED fields GMS sends per skill: the owner's ammo as bullet id, Phoenix's counter-attack assist, True Arachnid Reflection and the Solar Crest emblem. */
public class SummonedFieldsGoldenTest {

    private static final int RESISTANCE_INFANTRY = 400001019;
    private static final int PHOENIX = 3111005;

    private static Summon summon(int ownerId, int bullet, int skillId, int slv, int level, Position pos) {
        Char owner = mock(Char.class);
        when(owner.getId()).thenReturn(ownerId);
        when(owner.getBulletIDForAttack()).thenReturn(bullet);
        Summon summon = new Summon(-1);
        summon.setChr(owner);
        summon.setSkillID(skillId);
        summon.setCharLevel(level);
        summon.setSlv(slv);
        summon.setPosition(pos);
        summon.setMoveAction((byte) 4);
        summon.setTemplateId(0);
        summon.setBeforeFirstAttack(true);
        summon.setAttackActive(true);
        summon.setFlip(true);
        summon.setMaxWalkDistance(0);
        return summon;
    }

    private static String hex(Summon summon) {
        return PacketBytes.hex(Summoned.summonedCreated(summon, EnterType.Animation)).replace(" ", "").toLowerCase();
    }

    @Test
    public void resistanceInfantryCarriesTheOwnersAmmo() {
        Summon summon = summon(1000001, 2061000, RESISTANCE_INFANTRY, 11, 260, new Position(-279, 350));
        summon.setObjectId(11872334);
        summon.setCurFoothold((short) 6);
        summon.setMoveAbility(MoveAbility.Stop);
        summon.setAssistType(AssistType.Attack);
        summon.setSummonTerm(15);
        String expected = "8D0641420F004E28B500FB87D717040100000B000000E9FE5E010406000001010000000000010000"
                + "0000C8721F0000983A00000100000000000000000000000000000000000000000000000000FFFFFF"
                + "FF000000000000";
        assertEquals(expected.toLowerCase(), hex(summon));
    }

    @Test
    public void phoenixIsACounterAttackSummonThatWalks() {
        Summon summon = summon(1000002, 0, PHOENIX, 10, 200, new Position(616, -110));
        summon.setObjectId(621104);
        summon.setCurFoothold((short) 0);
        summon.setMoveAbility(MoveAbility.Walk);
        summon.setAssistType(AssistType.AttackCounter);
        summon.setSummonTerm(660);
        String expected = "8D0642420F00307A09005D782F00C80000000A000000680292FF0400000107010000000000010000"
                + "0000000000000020120A000100000000000000000000000000000000000000000000000000FFFFFF"
                + "FF000000000000";
        assertEquals(expected.toLowerCase(), hex(summon));
    }

    @Test
    public void trueArachnidReflectionIsAnExplosionAttackSummon() {
        Summon summon = summon(1000003, 0, 400001040, 30, 289, new Position(213, -16));
        summon.setObjectId(1349954);
        summon.setCurFoothold((short) 0);
        summon.setMoveAbility(MoveAbility.Stop);
        summon.setAssistType(AssistType.ExplosionAttack);
        summon.setSummonTerm(51);
        summon.setFlip(false);
        String expected = "8D0643420F00429914001088D7172101"
                + "00001E000000D500F0FF040000001201"
                + "00000000000100000000000000000038"
                + "C7000001010000000000000000000000"
                + "00000000000000000000000000FFFFFF"
                + "FF000000000000";
        assertEquals(expected.toLowerCase(), hex(summon));
    }

    @Test
    public void solarCrestEmblemWalks() {
        Summon summon = summon(1000003, 0, 400001060, 30, 289, new Position(213, -16));
        summon.setObjectId(1349956);
        summon.setCurFoothold((short) 0);
        summon.setMoveAbility(MoveAbility.Walk);
        summon.setAssistType(AssistType.Attack);
        summon.setSummonTerm(51);
        summon.setFlip(false);
        String expected = "8D0643420F00449914002488D7172101"
                + "00001E000000D500F0FF040000010101"
                + "00000000000100000000000000000038"
                + "C7000001010000000000000000000000"
                + "00000000000000000000000000FFFFFF"
                + "FF000000000000";
        assertEquals(expected.toLowerCase(), hex(summon));
    }

    @Test
    public void elderCrystalCarriesTheFourEntryList() {
        Summon summon = summon(1000001, 0, 152101000, 1, 288, new Position(36, 150));
        summon.setObjectId(11869653);
        summon.setCurFoothold((short) 0);
        summon.setMoveAbility(MoveAbility.FlyJaguar);
        summon.setAssistType(AssistType.AttackCounter);
        summon.setSummonTerm(1);
        summon.setBulletID(0);
        summon.setCount(150);
        summon.setState(4);
        summon.setFlip(false);
        String expected = "8D0641420F00D51DB50088E010092001000001000000240096000400000C07000000000000010000"
                + "00000000000000E80300000101000000000000000000000001960000000400000000000000000000"
                + "0000000000FFFFFFFF00000000000004000000010000000100000002000000010000000300000001"
                + "0000000400000001000000";
        assertEquals(expected.toLowerCase(), PacketBytes.hex(Summoned.summonedCreated(summon, EnterType.NoAnimation)).replace(" ", "").toLowerCase());
    }

    @Test
    public void reignOfDestructionHexaHasNoTailAndMytocrystalExpanseHasOneInt() {
        Summon base = summon(1000001, 0, 151100002, 1, 288, new Position(36, 150));
        Summon reign = summon(1000001, 0, 151141015, 1, 288, new Position(36, 150));
        Summon expanse = summon(1000001, 0, 152141505, 1, 288, new Position(36, 150));
        for (Summon x : new Summon[] {base, reign, expanse}) {
            x.setMoveAbility(MoveAbility.Stop);
            x.setAssistType(AssistType.Attack);
        }
        base.setSummonTerm(30000);
        reign.setSummonTerm(30000);
        expanse.setSummonTerm(30000);
        assertEquals(hex(base).length(), hex(reign).length());
        assertEquals(hex(base).length() + 8, hex(expanse).length());
    }

    @Test
    public void finalFlameElementalIsDrawnFromItsSkillWithNoTemplate() {
        Summon summon = summon(1000004, 0, 12120007, 10, 200, new Position(22, 102));
        summon.setObjectId(273176);
        summon.setCurFoothold((short) 3);
        summon.setMoveAbility(MoveAbility.Walk);
        summon.setAssistType(AssistType.None);
        summon.setSummonTermMs(8800);
        String expected = "8D0644420F00182B0400C7EFB800C80000000A00000016006600040300010001000000000001000000"
                + "000000000000602200000100000000000000000000000000000000000000000000000000FFFFFFFF000000000000";
        assertEquals(expected.toLowerCase(), hex(summon));
    }

    @Test
    public void shadowIllusionCopyFollowsAtTwiceTheServantDelay() {
        Summon summon = summon(1000005, 0, 14121055, 1, 150, new Position(608, -181));
        summon.setObjectId(1176295);
        summon.setCurFoothold((short) 13);
        summon.setMoveAbility(MoveAbility.WalkClone);
        summon.setAssistType(AssistType.None);
        summon.setActionDelay(400);
        summon.setMovementDelay(60);
        summon.setSummonTermMs(20000);
        summon.setFlip(false);
        String expected = "8D0645420F00E7F211005F78D700960000000100000060024BFF040D0008000100000000000100000000000000"
                + "0000900100003C000000204E00000101000000000000000000000000000000000000000000000000FFFFFFFF000000000000";
        assertEquals(expected.toLowerCase(), hex(summon));
    }
}
