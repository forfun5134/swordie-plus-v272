package net.swordie.ms.handlers.user;

import net.swordie.ms.client.anticheat.OffenseManager;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.damage.DamageCalc;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.MobAttackInfo;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.UserRemote;
import net.swordie.ms.events.Events;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.util.Position;
import net.swordie.ms.util.Rect;
import net.swordie.ms.util.Util;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.instance.Instance;
import net.swordie.ms.world.field.instance.instancehelper.epic.HighMountainInstanceHelper;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.LongSupplier;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * High Mountain's Mitra skills, from GMS (Kanna Dailies Weeklies 3, 271.4): the screen attack lists the normal
 * monsters a skill executes without damage, and GMS lowers Authority, sends the cooltime and takes the monster's HP.
 */
public class MitraScreenAttackTest {

    private static final int SUN_SURGE = 80003572, PROMINENCE = 80003574, UNLEASH_STRIKE = 80003576;
    private static final int UNLEASH = 80003578;
    private static final int MITRA_MORPH = 328;
    private static final int STAGE_1 = 993242000;
    private static final int CHAR_ID = 7;
    private static final int NORMAL_MOB = 0x016B0231, BOSS = 0x016B29EE;
    private static final long NORMAL_HP = 21_484_375L;
    // where the Sun Surge below was cast from and where its monster stood (the packet's own positions)
    private static final Position CASTER = new Position(-1319, 2399), IN_RANGE = new Position(-1036, 2399);
    // Skill.wz 80003572 lt / rb
    private static final Rect SUN_SURGE_RECT = new Rect(-775, -130, 48, 40);

    // 22:12:30.385: Sun Surge on one normal monster (n1 = 1)
    private static final String SUN_SURGE_NORMAL = "0100000005000000F4C1C4040100000000B30900008F3F5200D9FA5F09"
            + "D278614143B387D831026B01F4FB5F0900000000";
    // 22:15:17.790: Sun Surge on a boss (n2 = 1, five damage lines)
    private static final String SUN_SURGE_BOSS = "0000010005000000F4C1C4040100000000B309000013C8540001000C01"
            + "D278614143B387D8EE296B011301100100000000B7E55A020000000074EB3E02000000007895420200000000D5D9080200"
            + "0000003CE0430200000000";
    // the boss packet's header with hits = 0 and the normal monster in n2 (no damage lines either)
    private static final String SUN_SURGE_N2_NO_HITS = "0000010000000000F4C1C4040100000000B309000013C8540001000C01"
            + "D278614143B387D831026B01F4FB5F0900000000";
    // GMS's Out 2422 after them: Sun Surge 300 ms, Prominence 1000 ms (opcode 2422 first)
    private static final String SUN_SURGE_COOLTIME = "7609F4C1C4042C0100000000000001";
    private static final String PROMINENCE_COOLTIME = "7609F6C1C404E80300000000000001";
    // 22:45:10.353: Solar Flare with no targets (the header alone), then 22:45:10.427 its Out 2422 (and 350 -> 200)
    private static final String SOLAR_FLARE_EMPTY = "0000000001000000F7C1C4040100000000B109000085FE6F00EEFE2600"
            + "E0A3F341D10CA786";
    private static final String SOLAR_FLARE_COOLTIME = "7609F7C1C404E80300000000000001";
    private static final int SOLAR_FLARE = 80003575;
    // Skill.wz 80003575 lt / rb
    private static final Rect SOLAR_FLARE_RECT = new Rect(-420, -420, 420, 300);

    private Char chr;
    private Field field;
    private TemporaryStatManager tsm;
    private Mob normal;
    private Mob boss;
    private MockedStatic<SkillData> skillData;
    private final AtomicLong now = new AtomicLong(1_000_000L);

    @Before
    public void setUp() {
        chr = Mockito.mock(Char.class);
        field = Mockito.mock(Field.class);
        tsm = Mockito.mock(TemporaryStatManager.class);
        normal = mob(NORMAL_MOB, false, NORMAL_HP, IN_RANGE);
        boss = mob(BOSS, true, Long.MAX_VALUE, IN_RANGE);
        Mockito.when(chr.getId()).thenReturn(CHAR_ID);
        Mockito.when(chr.getField()).thenReturn(field);
        Mockito.when(chr.getFieldID()).thenReturn(STAGE_1);
        Mockito.when(chr.getPosition()).thenReturn(CASTER);
        Mockito.when(chr.getRectAround(Mockito.any(Rect.class))).thenCallRealMethod();
        Mockito.when(chr.getTemporaryStatManager()).thenReturn(tsm);
        morph(true);

        SkillInfo sunSurge = Mockito.mock(SkillInfo.class);
        Mockito.when(sunSurge.getFirstRect()).thenReturn(SUN_SURGE_RECT);
        skillData = Mockito.mockStatic(SkillData.class);
        skillData.when(() -> SkillData.getSkillInfoById(Mockito.anyInt())).thenReturn(Mockito.mock(SkillInfo.class));
        skillData.when(() -> SkillData.getSkillInfoById(SUN_SURGE)).thenReturn(sunSurge);
        SkillInfo solarFlare = Mockito.mock(SkillInfo.class);
        Mockito.when(solarFlare.getFirstRect()).thenReturn(SOLAR_FLARE_RECT);
        skillData.when(() -> SkillData.getSkillInfoById(SOLAR_FLARE)).thenReturn(solarFlare);
    }

    @After
    public void tearDown() {
        skillData.close();
    }

    private Mob mob(int oid, boolean isBoss, long hp, Position at) {
        Mob mob = Mockito.mock(Mob.class);
        Mockito.when(mob.isBoss()).thenReturn(isBoss);
        Mockito.when(mob.getHp()).thenReturn(hp);
        Mockito.when(mob.getPosition()).thenReturn(at);
        Mockito.when(field.getLifeByObjectID(oid)).thenReturn(mob);
        Mockito.when(field.getLifeByObjectID(Mob.class, oid)).thenReturn(mob);
        return mob;
    }

    private void morph(boolean mitra) {
        Option o = new Option();
        o.nOption = MITRA_MORPH;
        Mockito.when(tsm.hasStat(CharacterTemporaryStat.Morph)).thenReturn(mitra);
        Mockito.when(tsm.getOption(CharacterTemporaryStat.Morph)).thenReturn(o);
    }

    private AttackInfo decode(String hex) {
        AttackInfo ai = AttackHandler.decodeScreenAttack(chr, new InPacket(Util.getByteArrayByString(hex)));
        assertNotNull(ai);
        return ai;
    }

    private static MobAttackInfo screenTarget(int oid) {
        MobAttackInfo mai = new MobAttackInfo();
        mai.mobId = oid;
        mai.damages = new long[0];
        return mai;
    }

    private HighMountainInstanceHelper helper(int authority) throws ReflectiveOperationException {
        HighMountainInstanceHelper h = new HighMountainInstanceHelper();
        Instance instance = Mockito.mock(Instance.class);
        Mockito.when(instance.getChr()).thenReturn(chr);
        Mockito.when(chr.getInstance()).thenReturn(instance);
        set(h, "instance", instance);
        set(h, "stage", 1);
        set(h, "authority", authority);
        set(h, "clock", (LongSupplier) now::get);
        return h;
    }

    /** The attack as AttackHandler runs it once Char.payForSkill accepted it */
    private void cast(HighMountainInstanceHelper h, AttackInfo ai) {
        h.onAttackTargets(chr, ai);
        AttackHandler.countDamage(field, ai);
        h.onAttackAccepted(chr, ai);
    }

    private static Object get(Object o, String name) throws ReflectiveOperationException {
        java.lang.reflect.Field f = o.getClass().getDeclaredField(name);
        f.setAccessible(true);
        return f.get(o);
    }

    private static void set(Object o, String name, Object value) throws ReflectiveOperationException {
        for (Class<?> c = o.getClass(); c != null; c = c.getSuperclass()) {
            try {
                java.lang.reflect.Field f = c.getDeclaredField(name);
                f.setAccessible(true);
                f.set(o, value);
                return;
            } catch (NoSuchFieldException ignored) {
            }
        }
        throw new NoSuchFieldException(name);
    }

    private static int authority(HighMountainInstanceHelper h) throws ReflectiveOperationException {
        java.lang.reflect.Field f = HighMountainInstanceHelper.class.getDeclaredField("authority");
        f.setAccessible(true);
        return f.getInt(h);
    }

    private List<OutPacket> written() {
        ArgumentCaptor<OutPacket> sent = ArgumentCaptor.forClass(OutPacket.class);
        Mockito.verify(chr, Mockito.atLeast(0)).write(sent.capture());
        return sent.getAllValues();
    }

    private static void assertPacket(String hex, OutPacket packet) {
        assertArrayEquals(Util.getByteArrayByString(hex), packet.getData());
    }

    // ---------------------------------------------------------------------------------------------------- decode

    @Test
    public void firstListIsKeptApartFromTheHits() {
        AttackInfo ai = decode(SUN_SURGE_NORMAL);
        assertEquals(SUN_SURGE, ai.skillId);
        assertEquals(5, ai.hits);
        assertEquals(0, ai.mobAttackInfo.size());
        assertEquals(1, ai.screenTargets.size());
        assertEquals(NORMAL_MOB, ai.screenTargets.get(0).mobId);
        assertEquals(0, ai.screenTargets.get(0).damages.length);
        AttackHandler.countDamage(field, ai);
        assertEquals(0, ai.mobAttackInfo.size());
        assertEquals(0, ai.totalDamageDealt);
    }

    @Test
    public void bossComesWithItsDamage() {
        AttackInfo ai = decode(SUN_SURGE_BOSS);
        assertEquals(0, ai.screenTargets.size());
        assertEquals(1, ai.mobAttackInfo.size());
        assertEquals(BOSS, ai.mobAttackInfo.get(0).mobId);
        assertArrayEquals(new long[]{0x025AE5B7L, 0x023EEB74L, 0x02429578L, 0x0208D9D5L, 0x0243E03CL},
                ai.mobAttackInfo.get(0).damages);
    }

    @Test
    public void decodesWithoutAField() {
        Mockito.when(chr.getField()).thenReturn(null);
        AttackInfo ai = decode(SUN_SURGE_NORMAL);
        assertEquals(0, ai.screenTargets.get(0).templateID);
    }

    // ---------------------------------------------------------------------------------------- Sun Surge, payment

    @Test
    public void sunSurgeExecutesNormalMonstersAndPays() throws ReflectiveOperationException {
        HighMountainInstanceHelper h = helper(1000);
        AttackInfo ai = decode(SUN_SURGE_NORMAL);
        cast(h, ai);
        assertEquals(1, ai.mobAttackInfo.size());
        assertEquals(NORMAL_HP, ai.mobAttackInfo.get(0).fixedDamage);
        assertEquals(0, ai.mobAttackInfo.get(0).damages.length);
        assertEquals(970, authority(h));
        List<OutPacket> sent = written();
        assertEquals(1, sent.size());
        assertPacket(SUN_SURGE_COOLTIME, sent.get(0));

        MobAttackInfo executed = ai.mobAttackInfo.get(0);
        assertEquals(NORMAL_HP, executed.totalDamage);
        assertTrue(executed.mobDies);
        assertEquals(NORMAL_HP, ai.totalDamageDealt);
    }

    @Test
    public void bossKeepsTheClientsDamage() throws ReflectiveOperationException {
        HighMountainInstanceHelper h = helper(1000);
        AttackInfo ai = decode(SUN_SURGE_BOSS);
        cast(h, ai);
        assertEquals(0, ai.mobAttackInfo.get(0).fixedDamage);
        assertEquals(970, authority(h));
        assertEquals(0x025AE5B7L + 0x023EEB74L + 0x02429578L + 0x0208D9D5L + 0x0243E03CL,
                ai.mobAttackInfo.get(0).totalDamage);
    }

    @Test
    public void withoutAuthorityNothingIsHit() throws ReflectiveOperationException {
        HighMountainInstanceHelper h = helper(10);
        AttackInfo ai = decode(SUN_SURGE_NORMAL);
        cast(h, ai);
        assertEquals(0, ai.mobAttackInfo.size());
        assertEquals(10, authority(h));
        assertEquals(0, written().size());
    }

    // ------------------------------------------------------------------------------------------------ 1. Mitra form

    @Test
    public void outsideMitrasFormNothingIsHitOrPaid() throws ReflectiveOperationException {
        morph(false);
        HighMountainInstanceHelper h = helper(1000);
        AttackInfo boss = decode(SUN_SURGE_BOSS);
        cast(h, boss);
        AttackInfo normal = decode(SUN_SURGE_NORMAL);
        cast(h, normal);
        h.onShootObject(chr, PROMINENCE);
        assertEquals(0, boss.mobAttackInfo.size());
        assertEquals(0, normal.mobAttackInfo.size());
        assertEquals(1000, authority(h));
        assertEquals(0, written().size());
    }

    // ------------------------------------------------------------------------------- 2. Unleash strike, Prominence

    @Test
    public void unleashStrikeExecutesNothing() throws ReflectiveOperationException {
        Mockito.when(tsm.getOptByCTSAndSkill(CharacterTemporaryStat.IndieBuffIcon, UNLEASH)).thenReturn(new Option());
        HighMountainInstanceHelper h = helper(1000);
        AttackInfo ai = decode(SUN_SURGE_NORMAL);
        ai.skillId = UNLEASH_STRIKE;
        cast(h, ai);
        assertEquals(0, ai.mobAttackInfo.size());
        assertEquals(0, ai.totalDamageDealt);
    }

    @Test
    public void prominenceHitsNeedAPaidShot() throws ReflectiveOperationException {
        HighMountainInstanceHelper h = helper(1000);
        AttackInfo early = decode(SUN_SURGE_NORMAL);
        early.skillId = PROMINENCE;
        cast(h, early);
        assertEquals(0, early.mobAttackInfo.size());

        h.onShootObject(chr, PROMINENCE);
        assertEquals(900, authority(h));
        for (int i = 0; i < 5; i++) {
            AttackInfo ai = decode(SUN_SURGE_NORMAL);
            ai.skillId = PROMINENCE;
            cast(h, ai);
            assertEquals("hit packet " + (i + 1), NORMAL_HP, ai.mobAttackInfo.get(0).fixedDamage);
        }
        AttackInfo sixth = decode(SUN_SURGE_NORMAL);
        sixth.skillId = PROMINENCE;
        cast(h, sixth);
        assertEquals(0, sixth.mobAttackInfo.size());
        assertEquals(900, authority(h));

        h.onShootObject(chr, PROMINENCE);
        now.addAndGet(1001);
        AttackInfo late = decode(SUN_SURGE_NORMAL);
        late.skillId = PROMINENCE;
        cast(h, late);
        assertEquals(0, late.mobAttackInfo.size());
        assertEquals(800, authority(h));

        List<OutPacket> sent = written();
        assertEquals(2, sent.size());
        assertPacket(PROMINENCE_COOLTIME, sent.get(0));
    }

    // ------------------------------------------------------------------------------------------ 3. range and count

    @Test
    public void monstersOutOfRangeAreNotExecuted() throws ReflectiveOperationException {
        // behind the caster (facing right), past Sun Surge's doubled range (459 px back)
        mob(NORMAL_MOB, false, NORMAL_HP, new Position(CASTER.getX() - 600, CASTER.getY()));
        HighMountainInstanceHelper h = helper(1000);
        AttackInfo ai = decode(SUN_SURGE_NORMAL);
        cast(h, ai);
        assertEquals(0, ai.mobAttackInfo.size());
    }

    @Test
    public void atMostTheSkillsMobCountAndEachMonsterOnce() throws ReflectiveOperationException {
        HighMountainInstanceHelper h = helper(1000);
        AttackInfo ai = decode(SUN_SURGE_NORMAL);
        ai.screenTargets.add(screenTarget(NORMAL_MOB));
        for (int i = 1; i <= 120; i++) {
            mob(NORMAL_MOB + i, false, NORMAL_HP, IN_RANGE);
            ai.screenTargets.add(screenTarget(NORMAL_MOB + i));
        }
        cast(h, ai);
        assertEquals(100, ai.mobAttackInfo.size());
        assertEquals(100, ai.mobAttackInfo.stream().mapToInt(m -> m.mobId).distinct().count());
    }

    @Test
    public void secondListWithoutHitsIsNotExecuted() throws ReflectiveOperationException {
        HighMountainInstanceHelper h = helper(1000);
        AttackInfo ai = decode(SUN_SURGE_N2_NO_HITS);
        assertEquals(0, ai.screenTargets.size());
        assertEquals(1, ai.mobAttackInfo.size());
        cast(h, ai);
        assertEquals(0, ai.mobAttackInfo.get(0).fixedDamage);
        assertEquals(0, ai.totalDamageDealt);
    }

    // ---------------------------------------------------------------------------------------------- 6. null safety

    @Test
    public void shootObjectWithoutCharacterOrInstance() throws ReflectiveOperationException {
        HighMountainInstanceHelper h = helper(1000);
        h.onShootObject(null, PROMINENCE);
        Mockito.when(chr.getInstance()).thenReturn(null);
        Events.onShootObject(chr, PROMINENCE);
        Events.onAttackTargets(chr, decode(SUN_SURGE_NORMAL));
        Events.onAttackAccepted(chr, decode(SUN_SURGE_NORMAL));
        assertEquals(1000, authority(h));
    }

    // ----------------------------------------------------------------------------------------- remote broadcast

    // Out REMOTE_MELEE_ATTACK for SUN_SURGE_BOSS (chr 7, slv 1): count byte 0x15 (one mob, five hits), the boss
    // with its five damage lines, then Sun Surge's extra block and the extra-section byte
    private static final String SUN_SURGE_BOSS_REMOTE = "9D040700000000150000000001000000F4C1C4040000000000000000000000000000000000FF00"
            + "0000000000000000000000EE296B0100000000000000000000000000000000B7E55A020000000074EB3E0200000000789542"
            + "0200000000D5D90802000000003CE0430200000000000001000000";

    @Test
    public void othersSeeOnlyTheClientsOwnLines() throws ReflectiveOperationException {
        Mockito.when(chr.getSkillLevel(SUN_SURGE)).thenReturn(1);
        HighMountainInstanceHelper h = helper(1000);
        AttackInfo plain = decode(SUN_SURGE_BOSS);
        AttackInfo executing = decode(SUN_SURGE_BOSS);
        executing.screenTargets.add(screenTarget(NORMAL_MOB));
        for (int i = 1; i <= 20; i++) {
            mob(NORMAL_MOB + i, false, NORMAL_HP, IN_RANGE);
            executing.screenTargets.add(screenTarget(NORMAL_MOB + i));
        }
        cast(h, executing);
        assertEquals(22, executing.mobAttackInfo.size());

        byte[] remote = UserRemote.attack(chr, executing).getData();
        assertArrayEquals(UserRemote.attack(chr, plain).getData(), remote);
        StringBuilder hex = new StringBuilder();
        for (byte x : remote) {
            hex.append(String.format("%02X", x));
        }
        assertEquals(SUN_SURGE_BOSS_REMOTE, hex.toString());
    }

    // ------------------------------------------------------------------------------------- payment after accept

    @Test
    public void nothingIsPaidBeforeTheAttackIsAccepted() throws ReflectiveOperationException {
        HighMountainInstanceHelper h = helper(1000);
        AttackInfo ai = decode(SUN_SURGE_NORMAL);
        h.onAttackTargets(chr, ai);
        assertEquals(1, ai.mobAttackInfo.size());
        assertEquals(1000, authority(h));
        assertEquals(0, written().size());

        h.onShootObject(chr, PROMINENCE);
        for (int i = 0; i < 6; i++) {
            AttackInfo refused = decode(SUN_SURGE_NORMAL);
            refused.skillId = PROMINENCE;
            h.onAttackTargets(chr, refused);
        }
        AttackInfo accepted = decode(SUN_SURGE_NORMAL);
        accepted.skillId = PROMINENCE;
        cast(h, accepted);
        assertEquals(NORMAL_HP, accepted.mobAttackInfo.get(0).fixedDamage);
    }

    @Test
    public void aHitNoLongerPaidForLosesItsTargets() throws ReflectiveOperationException {
        HighMountainInstanceHelper h = helper(1000);
        AttackInfo ai = decode(SUN_SURGE_NORMAL);
        h.onAttackTargets(chr, ai);
        AttackHandler.countDamage(field, ai);
        set(h, "authority", 0);
        h.onAttackAccepted(chr, ai);
        assertEquals(0, ai.mobAttackInfo.size());
        assertEquals(0, ai.totalDamageDealt);
        assertEquals(0, written().size());
    }

    @Test
    public void anEmptySolarFlareCostsItsAuthorityAsInGms() throws ReflectiveOperationException {
        HighMountainInstanceHelper h = helper(350);
        AttackInfo ai = decode(SOLAR_FLARE_EMPTY);
        assertEquals(SOLAR_FLARE, ai.skillId);
        assertEquals(0, ai.mobAttackInfo.size() + ai.screenTargets.size());
        cast(h, ai);
        assertEquals(200, authority(h));
        List<OutPacket> sent = written();
        assertEquals(1, sent.size());
        assertPacket(SOLAR_FLARE_COOLTIME, sent.get(0));
    }

    // ------------------------------------------------------------------------------------------- range check, leave

    @Test
    public void executedMonstersAreNotRangeOffenses() throws ReflectiveOperationException {
        // in front of the caster (facing right), inside the doubled range but past the range check's 1.5 times
        mob(NORMAL_MOB, false, NORMAL_HP, new Position(CASTER.getX() + 1150, CASTER.getY()));
        net.swordie.ms.client.anticheat.OffenseManager offenses =
                Mockito.mock(OffenseManager.class);
        Mockito.when(chr.getOffenseManager()).thenReturn(offenses);
        HighMountainInstanceHelper h = helper(1000);
        AttackInfo ai = decode(SUN_SURGE_BOSS);
        ai.screenTargets.add(screenTarget(NORMAL_MOB));
        ai.chrPos = CASTER;
        cast(h, ai);
        assertEquals(2, ai.mobAttackInfo.size());

        new DamageCalc(chr, 1, 2, 3).checkSkillRange(ai);
        Mockito.verify(offenses, Mockito.never()).decreaseTrust();
        Mockito.verify(offenses).increaseTrust();
    }

    // 22:30:26.589: Solar Flare on a boss, cast at (-960, -52) facing right (the moves around it run through
    // (-960, -51)), the boss hit at (-681, -64)
    private static final String SOLAR_FLARE_BOSS = "0000010001000000F7C1C4040100000000B10900006793620040FCCCFF"
            + "E0A3F341D10CA7869ADE6B0157FDC0FF000000007820150200000000";
    private static final int SOLAR_FLARE_TARGET = 0x016BDE9A;
    // the Sun Surge boss packet cast from the normal monster's spot (CASTER), its boss hit at IN_RANGE
    private static final String SUN_SURGE_BOSS_AT_CASTER = "0000010005000000F4C1C4040100000000B309000013C85400D9FA5F09"
            + "D278614143B387D8EE296B01F4FB5F0900000000B7E55A020000000074EB3E02000000007895420200000000D5D9080200"
            + "0000003CE0430200000000";

    private OffenseManager rangeCheck(AttackInfo ai) {
        OffenseManager offenses = Mockito.mock(OffenseManager.class);
        Mockito.when(chr.getOffenseManager()).thenReturn(offenses);
        AttackHandler.countDamage(field, ai);
        new DamageCalc(chr, 1, 2, 3).checkSkillRange(ai);
        return offenses;
    }

    @Test
    public void castPositionIsTheCharactersPosition() {
        AttackInfo ai = decode(SOLAR_FLARE_BOSS);
        assertEquals(new Position(-960, -52), ai.chrPos);
        assertEquals(SOLAR_FLARE_TARGET, ai.mobAttackInfo.get(0).mobId);
        assertEquals(new Position(1, 268), decode(SUN_SURGE_BOSS).chrPos);
        assertEquals(CASTER, decode(SUN_SURGE_BOSS_AT_CASTER).chrPos);
    }

    @Test
    public void bossHitInRangeIsNotARangeOffense() {
        Position caster = new Position(-960, -52);
        Mockito.when(chr.getPosition()).thenReturn(caster);
        mob(SOLAR_FLARE_TARGET, true, Long.MAX_VALUE, new Position(-681, -64));
        AttackInfo ai = decode(SOLAR_FLARE_BOSS);
        OffenseManager offenses = rangeCheck(ai);
        Mockito.verify(offenses, Mockito.never()).decreaseTrust();
        Mockito.verify(offenses).increaseTrust();
    }

    @Test
    public void bossHitFarFromTheMapOriginIsNotARangeOffense() {
        AttackInfo ai = decode(SUN_SURGE_BOSS_AT_CASTER);
        assertEquals(1, ai.mobAttackInfo.size());
        OffenseManager offenses = rangeCheck(ai);
        Mockito.verify(offenses, Mockito.never()).decreaseTrust();
        Mockito.verify(offenses).increaseTrust();
    }

    @Test
    public void leavingClearsTheProminenceShot() throws ReflectiveOperationException {
        HighMountainInstanceHelper h = helper(1000);
        h.onShootObject(chr, PROMINENCE);
        assertEquals(1, ((java.util.Map<?, ?>) get(h, "prominenceShots")).size());
        h.onChrRemoved(chr);
        assertTrue(((java.util.Map<?, ?>) get(h, "prominenceShots")).isEmpty());
    }
}
