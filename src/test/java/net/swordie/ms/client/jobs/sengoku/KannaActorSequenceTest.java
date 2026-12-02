package net.swordie.ms.client.jobs.sengoku;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.connection.packet.PacketBytes;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.loaders.containerclasses.FieldInfo;
import net.swordie.ms.util.Position;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.Foothold;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * The actor packets GMS sends a Kanna for these steps: map entry, Haku shown, a Shikigami summoned, a move batch, the follow teleport, the
 * hide, a map change. Object ids and the character id are tokens (@0 .. @4 = Haku, Haku human, Oni, Tengu, Orochi;
 * @CHR), the rest are what GMS sends.
 */
public class KannaActorSequenceTest {

    private static final int CHAR = 0x0FD429;
    private static final double ONI_CLOCK = Double.longBitsToDouble(0x41057DB19F2AE07EL);
    private static final double HAKU_CLOCK = Float.intBitsToFloat(0x482C327D);
    private static final String[] HASH = {"0F3E1AF2", "0F3E1AF2", "9CEE2E4C", "C8D36316", "8A000DAD"};
    private static final String STAMP = "3E00 7EE02A9FB17D0541";
    private static final int PLACE = 14;

    private final List<String> owner = new ArrayList<>();
    private final List<String> others = new ArrayList<>();
    private Char chr;
    private Kanna kanna;

    @Before
    public void setUp() {
        chr = mock(Char.class);
        kanna = new Kanna(chr);
        Field field = mock(Field.class);
        when(chr.getId()).thenReturn(CHAR);
        when(chr.getField()).thenReturn(field);
        when(chr.getClient()).thenReturn(mock(Client.class));
        when(chr.getPosition()).thenReturn(new Position(-1895, 29));
        doAnswer(i -> owner.add(PacketBytes.hex(i.getArgument(0)).replace(" ", ""))).when(chr).write(any(OutPacket.class));
        doAnswer(i -> others.add(PacketBytes.hex(i.getArgument(0)).replace(" ", ""))).when(field)
                .broadcastPacket(any(OutPacket.class), any(Char.class));
        kanna.createActors();
        owner.clear();
        others.clear();
    }

    /** A warp's actor creation a second later would otherwise start the Shikigami follow on this mock for good. */
    @After
    public void tearDown() {
        when(chr.getField()).thenReturn(null);
        when(chr.getClient()).thenReturn(null);
        kanna.stopTimers();
    }

    private String entryStream() {
        kanna.createActors();
        others.clear();
        return owner.remove(0);
    }

    private String gms(String tokens) {
        String hex = "3F04" + tokens.replaceAll("\s+", "").replace("@CHR", le(CHAR));
        for (int type = 4; type >= 0; type--) {
            hex = hex.replace("@" + type, le(kanna.actorId(type)));
        }
        return hex.toUpperCase();
    }

    private static String le(int v) {
        return String.format("%02X%02X%02X%02X", v & 0xff, v >> 8 & 0xff, v >> 16 & 0xff, v >>> 24);
    }

    /** An update with the given properties per object; GMS lists all five, the untouched ones empty. */
    private static String update(String... props) {
        StringBuilder sb = new StringBuilder("@CHR 0B");
        for (int type = 0; type < 5; type++) {
            sb.append(" @").append(type).append(' ').append(HASH[type]).append(" 03 00 ")
                    .append(type < props.length ? props[type] : "").append(" 0000 0000 00");
        }
        return sb.toString();
    }

    private static String rpc(int type, int length, String body) {
        return "@CHR 09 " + String.format("%02X00", length) + " @" + type + " " + body;
    }

    private static String ack(int type, String counter) {
        return rpc(type, 10, "3D00 " + counter);
    }

    private void assertSent(List<String> actual, String... expected) {
        List<String> want = new ArrayList<>();
        for (String e : expected) {
            want.add(gms(e));
        }
        Assert.assertEquals(want, actual);
        actual.clear();
    }

    private void fromClient(int type, int rpc, String args) {
        String h = args.replaceAll("\s+", "");
        byte[] bytes = new byte[h.length() / 2];
        for (int i = 0; i < bytes.length; i++) {
            bytes[i] = (byte) Integer.parseInt(h.substring(2 * i, 2 * i + 2), 16);
        }
        kanna.handleRpc(kanna.actorId(type), rpc, bytes);
    }

    private static int count(String text, String part) {
        int n = 0;
        for (int i = text.indexOf(part); i >= 0; i = text.indexOf(part, i + 1)) {
            n++;
        }
        return n;
    }

    @Test
    public void mapEntryCreatesTheFoxShownAndSummonedAndTheRestHidden() {
        String stream = entryStream();
        for (String hash : HASH) {
            Assert.assertTrue(hash, stream.contains(hash + "03"));
        }
        Assert.assertEquals("owner: role autonomous, replicates, hidden", 4, count(stream, "110002120001130001"));
        Assert.assertEquals("the fox: shown", 1, count(stream, "110002120001130000"));
        Assert.assertEquals("the fox: bSummonedHaku", 1, count(stream, "42000000004500010000000000"));
        Assert.assertEquals("the human: not summoned", 1, count(stream, "42000000004500000000000000"));
    }

    @Test
    public void awayHakuIsCreatedHiddenAndNotSummoned() {
        hakuRecord("mode=Invisible");
        String stream = entryStream();
        Assert.assertEquals(5, count(stream, "110002120001130001"));
        Assert.assertEquals(2, count(stream, "42000000004500000000000000"));
    }

    @Test
    public void nothingIsSentForNewIdsBeforeTheClientHasThem() {
        when(chr.getField()).thenReturn(mock(Field.class));
        KannaShikigamiAi ai = new KannaShikigamiAi(kanna, chr, () -> 0);
        ai.place(Kanna.ONI, new Position(1, 2));
        Assert.assertFalse(ai.follow());
        Assert.assertTrue(owner.isEmpty());
        entryStream();
        ai.place(Kanna.ONI, new Position(1, 2));
        Assert.assertEquals(2, owner.size());
    }

    @Test
    public void everyActorIsPlacedBesideTheSummonerAtEntry() {
        KannaShikigamiAi ai = new KannaShikigamiAi(kanna, chr, () -> 0);
        int[][] spot = {{-151, -70}, {-151, -70}, {-1, -70}, {-101, -170}, {-251, -70}};
        String[] args = {"000017C300008CC2", "000017C300008CC2", "000080BF00008CC2", "0000CAC200002AC3",
                "00007BC300008CC2"};
        for (int type = 0; type < 5; type++) {
            ai.place(type, new Position(spot[type][0], spot[type][1]));
            assertSent(owner, rpc(type, 7, "4A00 00"), rpc(type, PLACE, "4400 " + args[type]));
        }
    }

    @Test
    public void hakuIsShownByTheClientAndFollowsOnItsTeleportCalls() {
        kanna.replicationClock = () -> HAKU_CLOCK;
        fromClient(0, 89, "01");
        assertSent(owner, update("1300 00 4100 7D322C48"));
        fromClient(0, 97, "");
        assertSent(owner, update("4100 00000000"));
        others.clear();
        standLeftOf405(chr.getField());
        fromClient(0, 92, "");
        assertSent(owner, rpc(0, PLACE, "4400 0080CA43 0000E842"));
        assertSent(others, rpc(0, PLACE, "4400 0080CA43 0000E842"));
        fromClient(1, 92, "");
        assertSent(owner, rpc(1, PLACE, "4400 0080CA43 0000E842"));
    }

    @Test
    public void hakuHidingItselfIsMirroredWithItsStandCleared() {
        fromClient(0, 89, "00");
        assertSent(owner, update("1300 01 4100 00000000"));
    }

    private void standLeftOf405(Field field) {
        when(chr.getPosition()).thenReturn(new Position(355, 116));
        when(chr.isLeft()).thenReturn(true);
        when(field.spotAlong(anyInt(), eq(405))).thenReturn(new double[]{405, 116});
    }

    @Test
    public void summonedOniIsPlacedShownStampedHiddenAndShownAgain() {
        kanna.replicationClock = () -> ONI_CLOCK;
        kanna.summonActor(Kanna.ONI, 55);
        assertSent(owner, rpc(2, 7, "4A00 00"), rpc(2, PLACE, "4400 00E0ECC4 0000E841"));
        fromClient(2, 89, "01");
        assertSent(owner, update(STAMP, STAMP, "1300 00 " + STAMP, STAMP, STAMP));
        fromClient(2, 89, "00");
        assertSent(owner, update("", "", "1300 01"));
        fromClient(2, 89, "01");
        assertSent(owner, update("", "", "1300 00"));
        fromClient(2, 97, "");
        assertSent(owner, update("", "", "4100 00000000"));
    }

    @Test
    public void everyMoveBatchIsAckedWithTheOneBefore() {
        String first = "01 01 00 53020000 000000000000000000 1F00";
        String second = "01 01 00 64020000 000000000000000000 1F00";
        fromClient(2, 60, first);
        assertSent(owner, ack(2, "42020000"));
        fromClient(2, 60, second);
        assertSent(owner, ack(2, "53020000"));
        fromClient(4, 60, first);
        assertSent(owner, ack(4, "42020000"));
    }

    @Test
    public void moveAckChainSurvivesAResummonAndAnExpiry() {
        String first = "01 01 00 53020000 000000000000000000 1F00";
        String second = "01 01 00 64020000 000000000000000000 1F00";
        String third = "01 01 00 70020000 000000000000000000 1F00";
        fromClient(2, 60, first);
        owner.clear();
        kanna.summonActor(Kanna.ONI, 55);
        owner.clear();
        fromClient(2, 60, second);
        assertSent(owner, ack(2, "53020000"));
        new KannaShikigamiAi(kanna, chr, () -> 0);
        fromClient(2, 60, third);
        assertSent(owner, ack(2, "64020000"));
    }

    @Test
    public void everyTeleportToTargetCallIsAnswered() {
        fromClient(2, 93, "");
        assertSent(owner, rpc(2, PLACE, "4400 00E0ECC4 0000E841"));
    }

    @Test
    public void sameMapWarpDropsTheOldIdsAndNothingIsLiveUntilCreated() {
        when(chr.getTemporaryStatManager()).thenReturn(mock(TemporaryStatManager.class));
        when(chr.getJob()).thenReturn((short) JobConstants.JobEnum.KANNA_4.getJobId());
        int before = kanna.actorId(Kanna.ONI);
        Assert.assertTrue(kanna.actorsLive());
        kanna.onWarp(chr.getField(), chr.getField());
        Assert.assertFalse(kanna.actorsLive());
        Assert.assertNotEquals(before, kanna.actorId(Kanna.ONI));
        Assert.assertFalse(kanna.isActorId(before));
    }

    private String setField(boolean characterData, boolean carried) {
        when(chr.getJob()).thenReturn((short) JobConstants.JobEnum.KANNA_4.getJobId());
        when(chr.getJobHandler()).thenReturn(kanna);
        when(chr.getTemporaryStatManager()).thenReturn(mock(TemporaryStatManager.class));
        OutPacket buffer = new OutPacket();
        Assert.assertEquals(carried, Kanna.encodeFieldActorsFor(chr, buffer, characterData));
        return PacketBytes.hex(buffer).replace(" ", "");
    }

    @Test
    public void mapChangeCarriesTheActorsInSetFieldAndSendsNoCreate() {
        kanna.summonActor(Kanna.ONI, 55);
        owner.clear();
        int before = kanna.actorId(Kanna.ONI);
        Field next = mock(Field.class);
        when(chr.getField()).thenReturn(next);
        String buffer = setField(false, true);
        int after = kanna.actorId(Kanna.ONI);
        Assert.assertNotEquals(before, after);
        Assert.assertFalse(kanna.isActorId(before));
        Assert.assertTrue(buffer.startsWith(le(kanna.actorId(5)) + "12D55A82"));
        Assert.assertEquals(1, count(buffer, "9337C6A5"));
        Assert.assertEquals("owner: role autonomous, replicates", 5, count(buffer, "1100021200011300"));
        Assert.assertEquals("the controller without slots 8-15", 0,
                count(buffer, "9337C6A50300010000000000000000000800"));
        Assert.assertFalse(kanna.actorsLive());
        kanna.onWarp(chr.getField(), next);
        Assert.assertEquals(after, kanna.actorId(Kanna.ONI));
        Assert.assertTrue(owner.isEmpty());
        Assert.assertFalse(kanna.actorsLive());
    }

    @Test
    public void characterDataSetFieldCarriesNoActorsAndKeepsItsIds() {
        Assert.assertEquals("", setField(true, false));
        int ids = kanna.actorId(Kanna.ONI);
        kanna.onWarp(chr.getField(), chr.getField());
        Assert.assertEquals(ids, kanna.actorId(Kanna.ONI));
        Assert.assertFalse(kanna.actorsLive());
    }

    @Test
    public void setFieldBeforeTheFirstCreateCarriesNoActors() {
        kanna = new Kanna(chr);
        Assert.assertEquals("", setField(false, false));
    }

    @Test
    public void createStartsWithTheUserController() {
        Assert.assertTrue(entryStream().startsWith(gms("@CHR 0B") + le(kanna.actorId(5)) + "12D55A82"));
    }

    @Test
    public void mapChangeCreatesAllFiveAgain() {
        kanna.summonActor(Kanna.ONI, 55);
        owner.clear();
        when(chr.getField()).thenReturn(mock(Field.class));
        Assert.assertEquals(4, count(entryStream(), "110002120001130001"));
    }

    @Test
    public void everyMapGetsFreshObjectIds() {
        int first = kanna.actorId(Kanna.ONI);
        Assert.assertEquals(first, kanna.actorId(Kanna.ONI));
        Assert.assertTrue(kanna.isActorId(first));
        when(chr.getField()).thenReturn(mock(Field.class));
        int second = kanna.actorId(Kanna.ONI);
        Assert.assertNotEquals(first, second);
        Assert.assertFalse(kanna.isActorId(first));
        Assert.assertTrue(kanna.isActorId(second));
        Assert.assertEquals(Kanna.ONI, second & 7);
        Char other = mock(Char.class);
        Field shared = chr.getField();
        when(other.getField()).thenReturn(shared);
        int third = new Kanna(other).actorId(Kanna.ONI);
        Assert.assertNotEquals(second & ~7, third & ~7);
    }

    @Test
    public void orderSpinningStrikePlaysTheActionBeginsTheAttackThenStampsEveryone() {
        kanna.summonActor(Kanna.ONI, 55);
        owner.clear();
        others.clear();
        KannaShikigamiAi ai = new KannaShikigamiAi(kanna, chr, () -> ONI_CLOCK);
        ai.onOrder(Kanna.HEXA_ORDER_SPINNING_STRIKE);
        assertSent(owner,
                rpc(2, 43, "4D00 03 0500 6F00 7200 6400 6500 7200 00000000 00000000 0000803F 0000803F 00000000 0000803F"),
                rpc(2, 26, "5300 50058302 01 00 00000000000000000000 00000000"),
                update(STAMP, STAMP, STAMP, STAMP, STAMP));
    }

    private void assertOrderLikeSpinningStrike(int skillId, String attackSkillLe) {
        kanna.summonActor(Kanna.ONI, 55);
        owner.clear();
        others.clear();
        KannaShikigamiAi ai = new KannaShikigamiAi(kanna, chr, () -> ONI_CLOCK);
        ai.onOrder(skillId);
        assertSent(owner,
                rpc(2, 43, "4D00 03 0500 6F00 7200 6400 6500 7200 00000000 00000000 0000803F 0000803F 00000000 0000803F"),
                rpc(2, 26, "5300 " + attackSkillLe + " 01 00 00000000000000000000 00000000"),
                update(STAMP, STAMP, STAMP, STAMP, STAMP));
    }

    @Test
    public void pulverizingStrikeInferredFromSpinningStrike() {
        assertOrderLikeSpinningStrike(Kanna.ORDER_PULVERIZING_STRIKE, le(42121055));
    }

    @Test
    public void hexaPulverizingStrikeInferredFromSpinningStrike() {
        assertOrderLikeSpinningStrike(Kanna.HEXA_ORDER_PULVERIZING_STRIKE, le(42141011));
    }

    /**
     * Unleash Soul-Searing Venom (400021155) plays the order action on Orochi and
     * begins its attack 400021156; GMS sends no last-attack stamp after it (one from another skill can come).
     */
    @Test
    public void soulSearingVenomSendsOrochiIntoItsAttackWithoutAStamp() {
        kanna.summonActor(Kanna.OROCHI, 55);
        owner.clear();
        others.clear();
        new KannaShikigamiAi(kanna, chr, () -> ONI_CLOCK).onOrder(Kanna.UNLEASH_SOUL_SEARING_VENOM);
        assertSent(owner,
                rpc(4, 43, "4D00 03 0500 6F00 7200 6400 6500 7200 00000000 00000000 0000803F 0000803F 00000000 0000803F"),
                rpc(4, 26, "5300 A4D6D717 01 00 00000000000000000000 00000000"));
    }

    @Test
    public void orderWithoutTableEntrySendsNothing() {
        kanna.summonActor(Kanna.ONI, 55);
        owner.clear();
        new KannaShikigamiAi(kanna, chr, () -> ONI_CLOCK).onOrder(Kanna.SUMMON_ONI);
        Assert.assertTrue(owner.isEmpty());
    }

    /** GMS 272.3: [Order] Execute plays the order on Orochi and begins 42121010, then stamps. */
    @Test
    public void orderExecuteSendsOrochiIntoItsAttack() {
        assertOrochiOrder(Kanna.ORDER_EXECUTE, "32B78202");
    }

    @Test
    public void hexaOrderExecuteSendsOrochiIntoTheHexaAttack() {
        assertOrochiOrder(Kanna.HEXA_ORDER_EXECUTE, le(42141024));
    }

    private void assertOrochiOrder(int skillId, String attackSkillLe) {
        kanna.summonActor(Kanna.OROCHI, 55);
        owner.clear();
        others.clear();
        new KannaShikigamiAi(kanna, chr, () -> ONI_CLOCK).onOrder(skillId);
        assertSent(owner,
                rpc(4, 43, "4D00 03 0500 6F00 7200 6400 6500 7200 00000000 00000000 0000803F 0000803F 00000000 0000803F"),
                rpc(4, 26, "5300 " + attackSkillLe + " 01 00 00000000000000000000 00000000"),
                update(STAMP, STAMP, STAMP, STAMP, STAMP));
    }

    @Test
    public void theFoxIsPutBehindTheSummonerOnTheFloorEverySecond() {
        standLeftOf405(chr.getField());
        KannaShikigamiAi ai = new KannaShikigamiAi(kanna, chr, () -> HAKU_CLOCK);
        Assert.assertTrue(ai.follow());
        assertSent(owner, rpc(0, 7, "4A00 00"), rpc(0, PLACE, "4400 0080CA43 0000E842"));
        assertSent(others, rpc(0, 7, "4A00 00"), rpc(0, PLACE, "4400 0080CA43 0000E842"));
        ai.followStand();
        assertSent(owner, update("4100 7D322C48"));
    }

    private void followOnSlope(int foothold, Position at, boolean left, Foothold... footholds) {
        Field field = chr.getField();
        FieldInfo info = mock(FieldInfo.class);
        when(field.getInfo()).thenReturn(info);
        when(field.spotAlong(anyInt(), anyInt())).thenCallRealMethod();
        for (Foothold f : footholds) {
            when(info.getFootholdById(f.getId())).thenReturn(f);
        }
        when(chr.getFoothold()).thenReturn((short) foothold);
        when(chr.isLeft()).thenReturn(left);
        when(chr.getPosition()).thenReturn(at);
        new KannaShikigamiAi(kanna, chr, () -> HAKU_CLOCK).follow();
    }

    @Test
    public void hakuStandsOnTheSlopeBehindTheSummonerAsGmsPutsIt() {
        followOnSlope(32, new Position(-94, 229), false,
                new Foothold(32, 0, 0, -168, 232, -73, 228, 33, 31, 0));
        assertSent(owner, rpc(0, 7, "4A00 00"), rpc(0, PLACE, "4400 000010C3 4EFD6643"));
    }

    @Test
    public void hakuIsPutJustAboveASlopeWhereTheNearestHeightLiesUnderIt() {
        followOnSlope(59, new Position(1272, 40), true,
                new Foothold(36, 0, 0, 1170, 32, 1260, 32, 59, 89, 0),
                new Foothold(59, 0, 0, 1260, 32, 1350, 92, 60, 36, 0),
                new Foothold(60, 0, 0, 1350, 92, 1440, 92, 54, 59, 0));
        assertSent(owner, rpc(0, 7, "4A00 00"), rpc(0, PLACE, "4400 0040A544 AAAA9242"));
    }

    @Test
    public void hakuStaysOnTheSummonersSlopeWhereTheNextFootholdTurns() {
        followOnSlope(35, new Position(-394, -641), false,
                new Foothold(34, 0, 0, -450, -642, -400, -645, 35, 33, 0),
                new Foothold(35, 0, 0, -400, -645, -390, -638, 36, 34, 0));
        assertSent(owner, rpc(0, 7, "4A00 00"), rpc(0, PLACE, "4400 0080C5C3 006020C4"));
    }

    @Test
    public void hakuStopsInsideThePlatformWhereThePieceBehindTurnsAsGmsPutsIt() {
        followOnSlope(50, new Position(-68, -515), false,
                new Foothold(49, 0, 0, -130, -502, -105, -513, 50, 0, 0),
                new Foothold(50, 0, 0, -105, -513, -39, -516, 51, 49, 0));
        assertSent(owner, rpc(0, 7, "4A00 00"), rpc(0, PLACE, "4400 0000C8C2 8C4E00C4"));
    }

    @Test
    public void hakuStopsInsideThePlatformAtAWallAsGmsPutsIt() {
        followOnSlope(66, new Position(-171, -325), false,
                new Foothold(65, 0, 0, -219, -300, -219, -325, 66, 0, 0),
                new Foothold(66, 0, 0, -219, -325, -141, -325, 67, 65, 0),
                new Foothold(67, 0, 0, -141, -325, -141, -300, 0, 66, 0));
        assertSent(owner, rpc(0, 7, "4A00 00"), rpc(0, PLACE, "4400 000056C3 0080A2C3"));
    }

    @Test
    public void hakuWalksOnThroughFootholdsOfTheSameSlope() {
        followOnSlope(39, new Position(-1746, 92), false,
                new Foothold(39, 0, 0, -1800, 92, -1710, 92, 88, 41, 0),
                new Foothold(41, 0, 0, -1890, 92, -1800, 92, 39, 58, 0));
        assertSent(owner, rpc(0, 7, "4A00 00"), rpc(0, PLACE, "4400 0080E0C4 0000B842"));
    }

    @Test
    public void hakuGetsTheSummonersHeightWhileItIsInTheAir() {
        followOnSlope(0, new Position(-419, -1063), false);
        assertSent(owner, rpc(0, 7, "4A00 00"), rpc(0, PLACE, "4400 0080EAC3 00E084C4"));
    }

    @Test
    public void flatFloorsKeepTheirExactHeight() {
        Assert.assertEquals(116f, KannaShikigamiAi.onTheFloor(116.0), 0f);
        Assert.assertEquals(-211.25f, KannaShikigamiAi.onTheFloor(-211.25), 0f);
    }

    @Test
    public void anAwayHakuIsNotFollowed() {
        hakuRecord("mode=Invisible");
        KannaShikigamiAi ai = new KannaShikigamiAi(kanna, chr, () -> HAKU_CLOCK);
        Assert.assertFalse(ai.follow());
        ai.followStand();
        Assert.assertTrue(owner.isEmpty());
        Assert.assertTrue(others.isEmpty());
    }

    @Test
    public void theHumanIsFollowedWhileItIsOut() {
        hakuRecord("mode=Human");
        standLeftOf405(chr.getField());
        Assert.assertTrue(new KannaShikigamiAi(kanna, chr, () -> HAKU_CLOCK).follow());
        assertSent(owner, rpc(1, 7, "4A00 00"), rpc(1, PLACE, "4400 0080CA43 0000E842"));
    }

    private String[] hakuRecord(String value) {
        String[] record = {value};
        QuestManager qm = mock(QuestManager.class);
        Quest quest = mock(Quest.class);
        when(chr.getQuestManager()).thenReturn(qm);
        when(qm.getQuestById(68295)).thenReturn(quest);
        when(quest.getQRKey()).thenReturn(68295);
        when(quest.getCustomQrValue()).thenAnswer(i -> record[0]);
        when(quest.getQRValue()).thenAnswer(i -> record[0]);
        when(quest.exMessageValue()).thenAnswer(i -> record[0]);
        doAnswer(i -> record[0] = i.getArgument(0)).when(quest).setQrValue(any());
        return record;
    }

    private static String recordMessage(String value) {
        StringBuilder hex = new StringBuilder("B5000DC70A0100").append(String.format("%02X00", value.length()));
        for (char c : value.toCharArray()) {
            hex.append(String.format("%02X", (int) c));
        }
        return hex.toString();
    }

    private static String summoned(int type, int value) {
        return "@CHR 0B @" + type + " 0F3E1AF2 03 00 4500 0" + value + " 0000 0000 00";
    }

    @Test
    public void hakuTheFamiliarGoesFoxHumanAwayAndBackAsGmsSummonsAndUnsummons() {
        String[] record = hakuRecord(null);
        standLeftOf405(chr.getField());
        kanna.cycleHaku();
        Assert.assertEquals("mode=Human", record[0]);
        Assert.assertEquals(recordMessage("mode=Human"), owner.remove(0));
        assertSent(owner, summoned(0, 0), rpc(0, 6, "5700"),
                rpc(1, 7, "4A00 00"), rpc(1, PLACE, "4400 0080CA43 0000E842"), summoned(1, 1), rpc(1, 6, "5700"),
                rpc(1, 7, "5200 01"));
        assertSent(others, summoned(0, 0), rpc(1, 7, "4A00 00"), rpc(1, PLACE, "4400 0080CA43 0000E842"),
                summoned(1, 1));
        kanna.cycleHaku();
        Assert.assertEquals(recordMessage("mode=Invisible"), owner.remove(0));
        assertSent(owner, summoned(1, 0), rpc(1, 6, "5700"));
        others.clear();
        kanna.cycleHaku();
        Assert.assertEquals(recordMessage(""), owner.remove(0));
        assertSent(owner, rpc(0, 7, "4A00 00"), rpc(0, PLACE, "4400 0080CA43 0000E842"), summoned(0, 1),
                rpc(0, 6, "5700"), rpc(0, 7, "5200 01"));
        Assert.assertEquals(Kanna.HAKU_FOX, kanna.hakuForm());
    }

    @Test
    public void ownerAttackStampsEveryShikigamiAtMostOncePerSecond() {
        KannaShikigamiAi ai = new KannaShikigamiAi(kanna, chr, () -> ONI_CLOCK);
        ai.onOwnerAttack();
        assertSent(owner, update(STAMP, STAMP, STAMP, STAMP, STAMP));
        ai.onOwnerAttack();
        Assert.assertTrue(owner.isEmpty());
    }

    @Test
    public void anEliteIsNamedAsOnisTargetTheWayGmsNamesIt() {
        KannaShikigamiAi ai = new KannaShikigamiAi(kanna, chr, () -> 0);
        ai.sendTarget(Kanna.ONI, 0x0B3A0A3C);
        assertSent(owner, update("", "", "3F00 3C0A3A0B", "", ""));
    }

    private KannaShikigamiAi leapAi(int mobId, Position mobAt) {
        KannaShikigamiAi ai = new KannaShikigamiAi(kanna, chr, () -> 0);
        Mob mob = mock(Mob.class);
        when(mob.getPosition()).thenReturn(mobAt);
        when(chr.getField().getLifeByObjectID(mobId)).thenReturn(mob);
        ai.trackTarget(Kanna.ONI, mobId);
        return ai;
    }

    private static final byte[] LEAP_SKILL = {0x4E, 0x05, (byte) 0x83, 0x02};

    @Test
    public void ownerHidesPlacesAndLeapsOniOnItsAttackLeapCall() {
        when(chr.getPosition()).thenReturn(new Position(3639, -1673));
        KannaShikigamiAi ai = leapAi(0x000F7688, new Position(3959, -1673));
        ai.handle(Kanna.ONI, kanna.actorId(Kanna.ONI), 99, LEAP_SKILL);
        assertSent(owner, rpc(2, 7, "4A00 00"), rpc(2, PLACE, "4400 00707745 0020D1C4"),
                rpc(2, 26, "6200 4E058302 00706345 0020D1C4 00707745 0020D1C4"), update("", "", "1300 01"));
        assertSent(others, rpc(2, 7, "4A00 00"), rpc(2, PLACE, "4400 00707745 0020D1C4"),
                update("", "", "1300 01"));
    }

    @Test
    public void attackLeapStartsFromWhereTheOniLastLanded() {
        when(chr.getPosition()).thenReturn(new Position(3639, -1673));
        KannaShikigamiAi ai = leapAi(0x000F7688, new Position(3959, -1673));
        ai.handle(Kanna.ONI, kanna.actorId(Kanna.ONI), 99, LEAP_SKILL);
        owner.clear();
        leapAi(0x000F7688, new Position(4655, -1673));
        ai.handle(Kanna.ONI, kanna.actorId(Kanna.ONI), 99, LEAP_SKILL);
        Assert.assertTrue(owner.get(2).contains(gms(rpc(2, 26, "6200 4E058302 00707745 0020D1C4 00789145 0020D1C4"))));
    }

    @Test
    public void attackLeapOfAMobThatIsGoneIsStillAnswered() {
        when(chr.getPosition()).thenReturn(new Position(3639, -1673));
        fromClient(2, 99, "4E058302");
        Assert.assertEquals(4, owner.size());
        owner.clear();
        fromClient(2, 99, "");
        Assert.assertTrue(owner.isEmpty());
    }
}
