package net.swordie.ms.life.mob;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.SkillStat;
import net.swordie.ms.client.jobs.common.HexaSkillHandler;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.loaders.MobData;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.loaders.containerclasses.MobInfo;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.world.field.Field;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Sol Hecate: Styx's bind is a bind type of its own: GMS lists it in MOB_BIND_REGISTER as type 11 with the skill's
 * subTime as its resist (271 Easy Lucid.txt 16:52:27.194: 0B 00 00 00 F6 68 CD 1D 00 00 00 00 98 B7 00 00, 47000 ms
 * with v271's subTime 47; v272's is 39), next to a super bind's entry still running (17:03:07.880).
 */
public class StyxBindResistTest {
    private static final int MOB = 8880150;
    private static final int CHR_ID = 0x000FD429;
    private static final int OTHER_BIND = 31121006; // Binding Darkness, one of the nine skills with the 90 s resist
    private static final int STYX_TIME = 4;
    private static final int STYX_RESIST_MS = 39_000;
    private static final int STYX_TYPE = 11;
    private static final int COUNT_AT = Short.BYTES + Integer.BYTES + 1;
    private static final int ENTRIES_AT = COUNT_AT + Integer.BYTES;

    private final List<OutPacket> broadcast = new ArrayList<>();
    private Field field;

    @Before
    public void aField() {
        field = new Field(450004150) {
            @Override
            public void broadcastPacket(OutPacket outPacket) {
                broadcast.add(outPacket);
            }
        };
        MobData.addMob(new MobInfo(MOB));
    }

    private Mob mob() {
        Mob mob = new Mob(MOB);
        mob.setObjectId(1);
        mob.setMaxHp(1000);
        mob.setHp(1000);
        mob.setField(field);
        return mob;
    }

    private static Char caster() {
        Char chr = new Char();
        chr.setId(CHR_ID);
        return chr;
    }

    private static Option styx() {
        Option o = new Option();
        o.nOption = 1;
        o.rOption = HexaSkillHandler.SOL_HECATE_STYX_BIND;
        o.tOption = STYX_TIME;
        o.mobStunSkillCooldown = STYX_RESIST_MS;
        return o;
    }

    private static int intAt(byte[] b, int at) {
        return (b[at] & 0xff) | (b[at + 1] & 0xff) << 8 | (b[at + 2] & 0xff) << 16 | (b[at + 3] & 0xff) << 24;
    }

    private byte[] lastBindRegister() {
        List<OutPacket> binds = broadcast.stream().filter(p -> p.getHeader() == OutHeader.MOB_BIND_REGISTER.getValue()).toList();
        return binds.get(binds.size() - 1).getData();
    }

    @Test
    public void styxIsListedAsItsOwnBindTypeWithItsResist() {
        Mob mob = mob();
        mob.getTemporaryStat().addStatOptionsAndBroadcast(caster(), MobStat.Freeze, styx());
        byte[] b = lastBindRegister();
        assertEquals(1, intAt(b, COUNT_AT));
        assertEquals(CHR_ID, intAt(b, ENTRIES_AT));
        assertEquals(STYX_TYPE, intAt(b, ENTRIES_AT + Integer.BYTES));
        assertEquals(HexaSkillHandler.SOL_HECATE_STYX_BIND, intAt(b, ENTRIES_AT + 2 * Integer.BYTES));
        int left = intAt(b, ENTRIES_AT + 4 * Integer.BYTES);
        assertTrue(left > STYX_RESIST_MS - 1000 && left <= STYX_RESIST_MS);
    }

    @Test
    public void styxBindsAMobThatResistsTheOtherBinds() {
        Mob mob = mob();
        mob.getTemporaryStat().addStatOptionsAndBroadcast(caster(), MobStat.Freeze, new Option(1, OTHER_BIND, 1));
        mob.getTemporaryStat().removeMobStat(MobStat.Freeze);
        mob.getTemporaryStat().addStatOptionsAndBroadcast(caster(), MobStat.Freeze, new Option(1, OTHER_BIND, 1));
        assertFalse(mob.getTemporaryStat().hasCurrentMobStat(MobStat.Freeze));

        mob.getTemporaryStat().addStatOptionsAndBroadcast(caster(), MobStat.Freeze, styx());
        assertTrue(mob.getTemporaryStat().hasCurrentMobStat(MobStat.Freeze));
        assertEquals(2, intAt(lastBindRegister(), COUNT_AT));
    }

    @Test
    public void aStyxBoundMobResistsStyxUntilTheResistEnds() {
        Mob mob = mob();
        MobTemporaryStat mts = mob.getTemporaryStat();
        mts.addStatOptionsAndBroadcast(caster(), MobStat.Freeze, styx());
        mts.removeMobStat(MobStat.Freeze);
        mts.addStatOptionsAndBroadcast(caster(), MobStat.Freeze, styx());
        assertFalse(mts.hasCurrentMobStat(MobStat.Freeze));

        mts.getStunCooldownMap().put(HexaSkillHandler.SOL_HECATE_STYX_BIND, System.currentTimeMillis() - 1);
        mts.addStatOptionsAndBroadcast(caster(), MobStat.Freeze, styx());
        assertTrue(mts.hasCurrentMobStat(MobStat.Freeze));
    }

    @Test
    public void v272StyxResistsFor39Seconds() {
        GameDataAssume.skills();
        assertEquals(STYX_RESIST_MS / 1000, SkillData.getSkillInfoById(HexaSkillHandler.SOL_HECATE_STYX_BIND)
                .getValue(SkillStat.subTime, 1));
    }
}
