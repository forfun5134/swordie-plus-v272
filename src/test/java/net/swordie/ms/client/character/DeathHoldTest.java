package net.swordie.ms.client.character;

import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.vmatrix.SpecialNode;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.client.jobs.Job;
import net.swordie.ms.client.jobs.common.GuildSkillHandler;
import net.swordie.ms.client.jobs.resistance.demon.Lethe;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.PacketBytes;
import net.swordie.ms.connection.packet.Summoned;
import net.swordie.ms.connection.packet.UserLocal;
import net.swordie.ms.enums.BaseStat;
import net.swordie.ms.enums.LeaveType;
import net.swordie.ms.enums.MoveAbility;
import net.swordie.ms.enums.Stat;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.handlers.user.UserStatHandler;
import net.swordie.ms.life.Summon;
import net.swordie.ms.util.Position;
import net.swordie.ms.world.field.Field;
import org.junit.Before;
import org.junit.Test;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.Booster;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.IndieBuffIcon;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.IndieDamR;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.IndiePAD;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * A death and its revive on GMS v272 (death, revive; in place): the summons leave with leave type 9 and the icon each shows,
 * every other buff stays, and the revive sends SET_BUFF_PROTECTOR 0 and brings the summons and icons back.
 */
public class DeathHoldTest {

    private static final String GMS_SUMMON_LEFT_AT_DEATH = "99 06 BB 8B C6 00 66 E5 46 00 09";
    private static final String GMS_REVIVE_BUFF_PROTECTOR = "30 05 00 00 00 00 00";
    private static final int GMS_CHAR_ID = 0xC68BBB;
    private static final int GMS_SUMMON_OID = 0x46E566;
    private static final int SUMMON_TERM_MS = 180_000;
    private static final int BUFF_MS = 600_000;
    private static final int POTION_ID = 2023658;

    private final List<OutPacket> sent = new CopyOnWriteArrayList<>();
    private Char chr;
    private Field field;
    private Summon vargr;
    private final SpecialNode specialNode = mock(SpecialNode.class);

    @Before
    public void aCharacterWithASummonAndBuffs() {
        field = new Field(450_011_120) {
            @Override
            public void broadcastPacket(OutPacket outPacket) {
                sent.add(outPacket);
            }
        };
        chr = new Char() {
            @Override
            public void write(OutPacket outPacket) {
                sent.add(outPacket);
            }

            @Override
            public int getTotalStat(BaseStat stat) {
                return 0;
            }

            @Override
            public int getMaxHP() {
                return 50_000;
            }

            @Override
            public SpecialNode getSpecialNode() {
                return specialNode;
            }
        };
        chr.setId(GMS_CHAR_ID);
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.getAvatarData().getCharacterStat().setName("Lethe");
        chr.setStat(Stat.mhp, 50_000);
        chr.setStat(Stat.hp, 0);
        chr.setPosition(new Position(576, 16));
        chr.setField(field);

        vargr = summonVargr(field);
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        tsm.putCharacterStatValue(IndieDamR, timed(10, GuildSkillHandler.BOSS_SLAYERS, BUFF_MS), true);
        tsm.putCharacterStatValue(IndiePAD, timed(30, -POTION_ID, BUFF_MS), true);
        tsm.putCharacterStatValue(Booster, timed(-2, 1101004, BUFF_MS), true);
        sent.clear();
    }

    /** A Vargr out in the field, with the icon that ends it. */
    private Summon summonVargr(Field in) {
        Summon summon = new Summon(-1);
        summon.setChr(chr);
        summon.setSkillID(Lethe.BECKON_VARGR);
        summon.setMoveAbility(MoveAbility.WalkAcrossFootHold);
        summon.setSummonTermMs(SUMMON_TERM_MS);
        summon.setSpawnTime(System.currentTimeMillis());
        summon.setPosition(new Position(100, 16));
        in.spawnLife(summon, null);
        Option icon = timed(1, Lethe.BECKON_VARGR, SUMMON_TERM_MS);
        icon.summon = summon;
        chr.getTemporaryStatManager().putCharacterStatValue(IndieBuffIcon, icon, true);
        return summon;
    }

    private Field otherField() {
        return new Field(450_011_100) {
            @Override
            public void broadcastPacket(OutPacket outPacket) {
                sent.add(outPacket);
            }
        };
    }

    private void die() {
        chr.setStat(Stat.hp, 0);
        chr.getDeathHold().onDeath(chr);
    }

    private static Option timed(int n, int r, int ms) {
        Option o = new Option(n, r, ms);
        o.setInMillis(true);
        return o;
    }

    @Test
    public void theSummonLeavesAsGmsAtTheDeath() {
        Summon summon = new Summon(-1);
        Char owner = mock(Char.class);
        when(owner.getId()).thenReturn(GMS_CHAR_ID);
        summon.setChr(owner);
        summon.setObjectId(GMS_SUMMON_OID);
        assertEquals(GMS_SUMMON_LEFT_AT_DEATH, PacketBytes.hex(Summoned.summonedRemoved(summon, LeaveType.OWNER_DEAD)));
    }

    @Test
    public void theReviveSendsGmsBuffProtector() {
        assertEquals(GMS_REVIVE_BUFF_PROTECTOR, PacketBytes.hex(UserLocal.setBuffProtector(0, false)));
    }

    @Test
    public void theDeathTakesOnlyTheSummonAndItsIcon() {
        chr.getDeathHold().onDeath(chr);

        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        assertTrue(field.getSummons().isEmpty());
        assertFalse(tsm.hasStat(IndieBuffIcon));
        assertNotNull(tsm.getOptByCTSAndSkill(IndieDamR, GuildSkillHandler.BOSS_SLAYERS));
        assertNotNull(tsm.getOptByCTSAndSkill(IndiePAD, -POTION_ID));
        assertTrue(tsm.hasStat(Booster));

        int reset = indexOf(OutHeader.TEMPORARY_STAT_RESET);
        int left = indexOf(OutHeader.SUMMONED_REMOVED);
        assertTrue("the icon's reset goes before the summon leaves, as GMS", reset >= 0 && reset < left);
        String removed = PacketBytes.hex(sent.get(left));
        assertTrue(removed, removed.endsWith(" 09"));
    }

    @Test
    public void theReviveInPlaceBringsTheSummonAndIconBackWithTheirTime() {
        Option icon = chr.getTemporaryStatManager().getOptByCTSAndSkill(IndieBuffIcon, Lethe.BECKON_VARGR);
        chr.getDeathHold().onDeath(chr);
        assertSame("the icon still ends its summon after the revive", vargr, icon.summon);
        sent.clear();

        chr.getDeathHold().reviveKeepingBuffs(chr);
        chr.heal(chr.getMaxHP(), false, true);

        assertEquals(GMS_REVIVE_BUFF_PROTECTOR, PacketBytes.hex(sent.get(0)));
        assertEquals(1, field.getSummons().size());
        Summon back = field.getSummons().iterator().next();
        assertSame(vargr, back);
        assertEquals(576, back.getPosition().getX());
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        assertSame(icon, tsm.getOptByCTSAndSkill(IndieBuffIcon, Lethe.BECKON_VARGR));
        assertTrue(icon.getRemainingTime() > SUMMON_TERM_MS - 60_000);
        assertNotNull(tsm.getOptByCTSAndSkill(IndieDamR, GuildSkillHandler.BOSS_SLAYERS));
        assertTrue(tsm.hasStat(Booster));
        assertTrue(indexOf(OutHeader.TEMPORARY_STAT_SET) > indexOf(OutHeader.SUMMONED_CREATED));
    }

    @Test
    public void aDeathWithoutSummonsOutSendsNothingAndStillTellsTheJob() {
        field.removeLife(vargr);
        Job job = mock(Job.class);
        chr.setJobHandler(job);
        sent.clear();

        chr.getDeathHold().onDeath(chr);

        assertTrue(sent.isEmpty());
        assertTrue(chr.getTemporaryStatManager().hasStat(IndieBuffIcon));
        verify(job).handleDeath();
    }

    /** GMS: the revive into 693100010 brings the summons along. */
    @Test
    public void aReviveInAnotherMapBringsTheSummonThere() {
        chr.getDeathHold().onDeath(chr);
        Field town = otherField();
        chr.setField(town);

        chr.heal(chr.getMaxHP(), false, true);

        assertEquals(1, town.getSummons().size());
        assertSame(vargr, town.getSummons().iterator().next());
        assertTrue(field.getSummons().isEmpty());
        assertEquals(1, chr.getTemporaryStatManager().getOptions(IndieBuffIcon).size());
        assertFalse(chr.getDeathHold().isHolding());
    }

    @Test
    public void aReviveInAnotherMapEndsASummonThatStaysBehindOnAMapChange() {
        vargr.setMoveAbility(MoveAbility.Stop);
        chr.getTemporaryStatManager().putCharacterStatValue(Booster, timed(-1, Lethe.BECKON_VARGR, BUFF_MS), true);
        chr.getDeathHold().onDeath(chr);
        Field town = otherField();
        chr.setField(town);

        chr.heal(chr.getMaxHP(), false, true);

        assertTrue(town.getSummons().isEmpty());
        assertTrue(field.getSummons().isEmpty());
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        assertFalse(tsm.hasStat(IndieBuffIcon));
        assertFalse(tsm.hasStatBySkillId(Lethe.BECKON_VARGR));
        assertNotNull(tsm.getOptByCTSAndSkill(IndieDamR, GuildSkillHandler.BOSS_SLAYERS));
        assertFalse(chr.getDeathHold().isHolding());
    }

    @Test
    public void aReviveInTheDeathMapBringsBackEvenASummonThatStaysBehindOnAMapChange() {
        vargr.setMoveAbility(MoveAbility.Stop);
        chr.getDeathHold().onDeath(chr);

        chr.heal(chr.getMaxHP(), false, true);

        assertEquals(1, field.getSummons().size());
        assertSame(vargr, field.getSummons().iterator().next());
        assertTrue(chr.getTemporaryStatManager().hasStat(IndieBuffIcon));
    }

    @Test
    public void aWarpWhileStillDeadBringsNothingBackUntilTheHeal() {
        chr.getDeathHold().onDeath(chr);
        Field next = otherField();
        chr.setField(next); // a scene's warp of the dead character

        assertTrue(next.getSummons().isEmpty());
        assertTrue(chr.getDeathHold().isHolding());

        chr.heal(chr.getMaxHP(), false, true);

        assertEquals(1, next.getSummons().size());
    }

    @Test
    public void aWarpReviveThenAnotherDeathAndReviveGivesOneSet() {
        chr.getDeathHold().onDeath(chr);
        Field next = otherField();
        chr.setField(next);
        chr.heal(chr.getMaxHP(), false, true); // an instance heals the dead on entry

        die();
        chr.heal(chr.getMaxHP(), false, true);
        chr.getDeathHold().returnAfterRevive(chr); // a revive handler's own call finds nothing left

        assertEquals(1, next.getSummons().size());
        assertSame(vargr, next.getSummons().iterator().next());
        assertEquals(1, chr.getTemporaryStatManager().getOptions(IndieBuffIcon).size());
        assertTrue(field.getSummons().isEmpty());
    }

    @Test
    public void aFailingDeathCountPacketStillLeavesTheCharacterDown() {
        Char failing = new Char() {
            @Override
            public void write(OutPacket outPacket) {
                if (outPacket.getHeader() == OutHeader.DEATH_COUNT_INFO_2.getValue()) {
                    throw new IllegalStateException("send failed");
                }
            }

            @Override
            public int getMaxHP() {
                return 50_000;
            }

            @Override
            public SpecialNode getSpecialNode() {
                return specialNode;
            }
        };
        failing.setId(GMS_CHAR_ID);
        failing.setAvatarData(new AvatarData());
        failing.getAvatarData().setCharacterStat(new CharacterStat(true));
        failing.setStat(Stat.mhp, 50_000);
        failing.setStat(Stat.hp, 1);
        failing.setDeathCount(3);
        failing.setField(field);

        assertThrows(IllegalStateException.class, failing::die);

        assertEquals(0, failing.getHP());
    }

    @Test
    public void aSecondDeathWhileStillDownIsNoDeath() {
        chr.setStat(Stat.hp, 1);
        chr.setDeathCount(3);
        Option icon = chr.getTemporaryStatManager().getOptByCTSAndSkill(IndieBuffIcon, Lethe.BECKON_VARGR);
        chr.setStat(Stat.hp, 0);
        chr.die();
        chr.die(); // a GM's !hp 0, a boss pattern or a Lapidification expiry on the dead character

        assertEquals(2, chr.getDeathCount());
        assertEquals(1, sent.stream().filter(p -> p.getHeader() == OutHeader.DEATH_COUNT_INFO_2.getValue()).count());
        chr.heal(chr.getMaxHP(), false, true);

        assertEquals(1, field.getSummons().size());
        assertSame(vargr, field.getSummons().iterator().next());
        assertEquals(1, chr.getTemporaryStatManager().getOptions(IndieBuffIcon).size());
        assertSame(icon, chr.getTemporaryStatManager().getOptByCTSAndSkill(IndieBuffIcon, Lethe.BECKON_VARGR));
    }

    @Test
    public void aHoldIsDroppedWhenHpCameBackWithoutAHealEvenWithNoNewSummon() {
        chr.getDeathHold().onDeath(chr);
        chr.setStat(Stat.hp, 1);

        die();
        chr.heal(chr.getMaxHP(), false, true);

        assertTrue(field.getSummons().isEmpty());
        assertFalse(chr.getTemporaryStatManager().hasStat(IndieBuffIcon));
    }

    @Test
    public void aHoldNoReviveTookBackIsDroppedAtTheNextDeath() {
        chr.getDeathHold().onDeath(chr);
        chr.setStat(Stat.hp, 1); // raised without a heal, as a GM or script sets HP
        Summon again = summonVargr(field);

        die();
        chr.heal(chr.getMaxHP(), false, true);

        assertEquals(1, field.getSummons().size());
        assertSame(again, field.getSummons().iterator().next());
        assertEquals(1, chr.getTemporaryStatManager().getOptions(IndieBuffIcon).size());
    }

    @Test
    public void aLivingCharacterGetsNoBossRevive() {
        chr.setStat(Stat.hp, 100);

        UserStatHandler.reviveInBoss(chr);

        assertTrue(sent.isEmpty());
        assertEquals(100, chr.getHP());
    }

    private int indexOf(OutHeader header) {
        for (int i = 0; i < sent.size(); i++) {
            if (sent.get(i).getHeader() == header.getValue()) {
                return i;
            }
        }
        return -1;
    }
}
