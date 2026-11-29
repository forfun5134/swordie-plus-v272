package net.swordie.ms.client.character.union;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.User;
import net.swordie.ms.client.anticheat.OffenseManager;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.damage.DamageCalc;
import net.swordie.ms.client.character.damage.Rand32;
import net.swordie.ms.client.character.keys.FuncKeyMap;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.skills.HologramSkills;
import net.swordie.ms.client.character.skills.SkillUseSource;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.MobAttackInfo;
import net.swordie.ms.client.jobs.Job;
import net.swordie.ms.client.jobs.Zero;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.FuncKeyMappedMan;
import net.swordie.ms.enums.BaseStat;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.handlers.user.AttackHandler;
import net.swordie.ms.life.drop.Drop;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.loaders.MobData;
import net.swordie.ms.loaders.containerclasses.MobInfo;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.instance.Instance;
import org.junit.Assert;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** A champion tagged in during the Champion Raid plays as a logged-in character on the owner's session. */
public class ChampionRaidTagTest {

    private static final short ZERO_JOB = 10112;
    /** A logged-in character's base buff time, drop and the like rates (Char#initBaseStats). */
    private static final long BASE_RATE = 100;

    @Test
    public void aTaggedChampionThatWasNotLoggedInPlaysAsOnline() {
        Account acc = new Account(0, WorldId.Bera.getVal()) {
            private final Set<Char> characters = new HashSet<>();

            @Override
            public Set<Char> getCharacters() {
                return characters;
            }
        };
        User user = new User();
        Char zero = new Char(acc, "Champion", 0, 0, ZERO_JOB, (short) 0, (byte) 1, (byte) 0, 21173, 37141,
                new int[0]);
        zero.getAvatarData().getCharacterStat().setJob(ZERO_JOB);
        Assert.assertFalse(zero.isOnline());

        ChampionRaid.takeOver(zero, null, user, acc);

        Assert.assertTrue(zero.isOnline());
        Assert.assertSame(user, zero.getUser());
        Assert.assertSame(acc, zero.getAccount());
        Assert.assertTrue(zero.getJobHandler() instanceof Zero);
        Assert.assertEquals("its stats are worked out as at a login", Long.valueOf(BASE_RATE),
                zero.getBaseStats().get(BaseStat.buffTimeR));
    }

    /** A monster of this test alone: which one doesn't matter. */
    private static final int STAGE_MOB = 9_999_539;
    private static final long MOB_HP = 1_000_000;
    private static final int OWNER_ID = 9_100_001;
    private static final int ZERO_ID = 9_100_002;
    private static final int LETHE_ID = 9_100_003;
    private static final int OUTSIDER_ID = 9_100_004;
    private static final int INFO_HEADER_BYTES = 12;

    private static Char character(int id) {
        Char chr = new Char() {
        };
        chr.setId(id);
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.getAvatarData().getCharacterStat().setName("Champion" + id);
        chr.setSkills(ConcurrentHashMap.newKeySet());
        chr.setQuestManager(new QuestManager(chr));
        chr.setPotentials(ConcurrentHashMap.newKeySet());
        return chr;
    }

    /** A running raid of the owner with Zero and Lethe, Zero on screen. */
    private static ChampionRaid.Run raid(Char owner, Char zero, Char lethe) {
        ChampionRaid.Run run = new ChampionRaid.Run(owner, null);
        run.members.add(new ChampionRaid.Member(0, owner));
        ChampionRaid.Member onScreen = new ChampionRaid.Member(1, zero);
        run.members.add(onScreen);
        run.members.add(new ChampionRaid.Member(2, lethe));
        run.active = onScreen;
        ChampionRaid.register(run);
        return run;
    }

    private static Mob stageMob(Field field) {
        MobData.addMob(new MobInfo(STAGE_MOB));
        Mob mob = new Mob(STAGE_MOB);
        mob.setField(field);
        mob.setMaxHp(MOB_HP);
        mob.setHp(MOB_HP);
        field.spawnLife(mob, null);
        return mob;
    }

    @Test
    public void theSquadsDamageIsTheChampionOnScreensSoAreItsKillsAndDrops() {
        Char owner = character(OWNER_ID);
        Char zero = character(ZERO_ID);
        Char lethe = character(LETHE_ID);
        Field field = new Field(ChampionRaid.STAGES[0]);
        Mob hitBeforeTheTag = stageMob(field);
        hitBeforeTheTag.addDamage(owner, 500);
        ChampionRaid.Run run = raid(owner, zero, lethe);
        try {
            ChampionRaid.handOverDamage(field, owner, zero);
            Assert.assertSame("the owner's earlier damage is Zero's now", zero, hitBeforeTheTag.getMostDamageChar());
            Assert.assertEquals(500, hitBeforeTheTag.getDamageDone(zero));
            Assert.assertEquals(0, hitBeforeTheTag.getDamageDone(owner));

            Mob hitAfter = stageMob(field);
            hitAfter.addDamage(owner, 900);
            hitAfter.addDamage(zero, 100);
            Assert.assertSame("an off-screen member's damage (a burn still ticking) counts for Zero", zero,
                    hitAfter.getMostDamageChar());
            Assert.assertEquals(Set.of(zero), hitAfter.getDamageDone().keySet());

            Assert.assertSame(zero, ChampionRaid.onScreen(owner));
            Assert.assertSame(zero, ChampionRaid.onScreen(lethe));
            Char outsider = character(OUTSIDER_ID);
            Assert.assertSame(outsider, ChampionRaid.onScreen(outsider));
        } finally {
            ChampionRaid.unregister(run);
        }
        Assert.assertSame("after the raid everyone is themselves again", owner, ChampionRaid.onScreen(owner));
    }

    @Test
    public void aDropOfAChampionTaggedAwayIsTheOneOnScreensToPickUp() {
        Char owner = character(OWNER_ID);
        Char zero = character(ZERO_ID);
        Char lethe = character(LETHE_ID);
        Drop drop = new Drop(0);
        drop.setOwnerID(LETHE_ID);
        Assert.assertFalse(drop.canBePickedUpBy(zero));
        ChampionRaid.Run run = raid(owner, zero, lethe);
        try {
            Assert.assertTrue("Lethe's drop, Zero on screen", drop.canBePickedUpBy(zero));
            Assert.assertFalse("someone outside the squad", drop.canBePickedUpBy(character(OUTSIDER_ID)));
        } finally {
            ChampionRaid.unregister(run);
        }
        Assert.assertFalse("after the raid the drop is Lethe's alone", drop.canBePickedUpBy(zero));
    }

    @Test
    public void aChampionsKeyMapsAreItsKeyPresetsAsAtLogin() {
        Char lethe = character(LETHE_ID);
        List<FuncKeyMap> presets = new ArrayList<>();
        presets.add(FuncKeyMap.getDefaultMapping(FuncKeyMap.ALTERNATIVE_KEY_SETTING));
        presets.add(FuncKeyMap.getDefaultMapping(1));
        lethe.setFuncKeyMap(presets);

        OutPacket info = new OutPacket();
        ChampionInfo.of(ChampionInfo.Part.KeyMaps, 2, lethe, null).encode(info);
        byte[] infoData = info.getData();
        byte[] keys = Arrays.copyOfRange(infoData, INFO_HEADER_BYTES, infoData.length);

        byte[] login = FuncKeyMappedMan.funcKeyMappedManInit(lethe).getData();
        byte[] loginPresets = Arrays.copyOfRange(login, Short.BYTES, login.length - 1);
        Assert.assertArrayEquals(loginPresets, keys);
    }

    @Test
    public void championsThatPlayedOnTheOwnersSessionAreSavedTheOwnerAndTheUnplayedAreNot() {
        Char owner = character(OWNER_ID);
        Char zero = character(ZERO_ID);
        Char lethe = character(LETHE_ID);
        ChampionRaid.Run run = raid(owner, zero, lethe);
        List<Char> saved = new ArrayList<>();
        Consumer<Char> realSave = ChampionRaid.championSave;
        ChampionRaid.championSave = saved::add;
        try {
            ChampionRaid.Member ownerMember = run.members.get(0);
            ChampionRaid.Member zeroMember = run.members.get(1);
            ownerMember.played = true;
            zeroMember.played = true;
            for (ChampionRaid.Member m : run.members) {
                ChampionRaid.saveChampion(run, m);
            }
            Assert.assertEquals("Zero played, Lethe never came on, the owner saves at its own logout", List.of(zero),
                    saved);
        } finally {
            ChampionRaid.championSave = realSave;
            ChampionRaid.unregister(run);
        }
    }

    private static final int SEED_1 = 11, SEED_2 = 22, SEED_3 = 33;
    private static final int ROLLS_BEFORE_THE_TAG = 5;
    private static final int TARGET_OID = 7_000_001;
    private static final long HIT = 1234;
    private static final int TARGET_HP = 1_000_000;
    /** DamageCalc rolls this many numbers per monster hit. */
    private static final int CHECK_ROLLS_PER_TARGET = 11;

    /** A raid of the owner (on screen, seeded by its SET_FIELD) with Zero, on a field that takes anything. */
    private static ChampionRaid.Run seededRaid(Char owner, Char zero, Field field) {
        Client client = mock(Client.class);
        owner.setClient(client);
        User user = mock(User.class);
        OffenseManager offense = mock(OffenseManager.class);
        when(offense.doSampleTest()).thenReturn(true);
        when(user.getOffenseManager()).thenReturn(offense);
        owner.setUser(user);
        owner.setField(field);
        owner.setDamageCalc(new DamageCalc(owner, SEED_1, SEED_2, SEED_3));
        Instance instance = mock(Instance.class);
        when(instance.getChars()).thenReturn(new ArrayList<>());
        ChampionRaid.Run run = new ChampionRaid.Run(owner, instance);
        run.members.add(new ChampionRaid.Member(0, owner));
        run.members.add(new ChampionRaid.Member(1, zero));
        run.active = run.members.get(0);
        ChampionRaid.register(run);
        return run;
    }

    /**
     * A tag sends no SET_FIELD, so the client goes on with the damage random numbers its last SET_FIELD seeded: the
     * champion tagged in continues them, and so does the owner when it comes back.
     */
    @Test
    public void aTaggedChampionGoesOnWithTheSessionsDamageRandomNumbersAndSoDoesTheOwnerBack() {
        Char owner = character(OWNER_ID);
        Char zero = character(ZERO_ID);
        Assert.assertNull("never logged in this session", zero.getDamageCalc());
        ChampionRaid.Run run = seededRaid(owner, zero, mock(Field.class, RETURNS_DEEP_STUBS));
        Rand32 client = new Rand32();
        client.seed(SEED_1, SEED_2, SEED_3);
        try {
            for (int i = 0; i < ROLLS_BEFORE_THE_TAG; i++) {
                Assert.assertEquals(client.random(), owner.getDamageCalc().getRand().random());
            }
            ChampionRaid.swapTo(run, run.members.get(1));
            DamageCalc zeros = zero.getDamageCalc();
            Assert.assertNotNull("Zero's attacks are checked with the session's numbers", zeros);
            Assert.assertSame(zero, zeros.getChr());
            Assert.assertEquals("where the owner left off", client.random(), zeros.getRand().random());

            ChampionRaid.swapTo(run, run.members.get(0));
            Assert.assertSame(owner, owner.getDamageCalc().getChr());
            Assert.assertEquals("the owner back goes on from Zero's", client.random(),
                    owner.getDamageCalc().getRand().random());
        } finally {
            ChampionRaid.unregister(run);
        }
    }

    /** The tagged-in champion's attack goes through the attack handler: the hit lands and its damage check runs. */
    @Test
    public void aTaggedChampionsAttackLandsAndIsChecked() {
        Char owner = character(OWNER_ID);
        Char zero = character(ZERO_ID);
        Field field = mock(Field.class, RETURNS_DEEP_STUBS);
        Mob target = mock(Mob.class, RETURNS_DEEP_STUBS);
        when(target.getHp()).thenReturn((long) TARGET_HP);
        doReturn(target).when(field).getLifeByObjectID(Mob.class, TARGET_OID);
        ChampionRaid.Run run = seededRaid(owner, zero, field);
        try {
            ChampionRaid.swapTo(run, run.members.get(1));
            Char onScreen = spy(zero);
            Client client = mock(Client.class);
            when(client.getChr()).thenReturn(onScreen);
            doReturn(mock(Job.class)).when(onScreen).getJobHandler();
            doReturn(mock(HologramSkills.class)).when(onScreen).getHologramSkills();
            AttackInfo attack = new AttackInfo();
            doReturn(true).when(onScreen).payForSkill(0, 0, attack, attack.sui, SkillUseSource.AttackUseRequest);
            MobAttackInfo hit = new MobAttackInfo();
            hit.mobId = TARGET_OID;
            hit.damages = new long[]{HIT};
            attack.mobAttackInfo.add(hit);

            AttackHandler.attackAs(client, attack);

            verify(target).damage(eq(onScreen), eq(HIT));
            verify(onScreen).getHologramSkills();
            Rand32 clientRolls = new Rand32();
            clientRolls.seed(SEED_1, SEED_2, SEED_3);
            for (int i = 0; i < CHECK_ROLLS_PER_TARGET; i++) {
                clientRolls.random();
            }
            Assert.assertEquals("the damage check rolled the session's numbers", clientRolls.random(),
                    zero.getDamageCalc().getRand().random());
        } finally {
            ChampionRaid.unregister(run);
        }
    }
}
