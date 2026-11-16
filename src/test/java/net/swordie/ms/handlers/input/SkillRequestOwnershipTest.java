package net.swordie.ms.handlers.input;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.shootobject.ShootObjectSkillInfo;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.client.jobs.Job;
import net.swordie.ms.client.jobs.legend.Evan;
import net.swordie.ms.client.jobs.nova.Cadena;
import net.swordie.ms.client.jobs.resistance.BattleMage;
import net.swordie.ms.client.party.Party;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.constants.JobConstants.JobEnum;
import net.swordie.ms.handlers.life.SummonedHandler;
import net.swordie.ms.handlers.user.JobSkillHandler;
import net.swordie.ms.handlers.user.SkillHandler;
import net.swordie.ms.life.Summon;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.mockutil.SettingsRouteFixture;
import net.swordie.ms.util.Position;
import net.swordie.ms.util.Rect;
import net.swordie.ms.util.Util;
import net.swordie.ms.world.field.Field;
import org.apache.logging.log4j.Level;
import org.junit.Test;
import org.mockito.ArgumentCaptor;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Skill requests carry a client skill id: each passes only for a skill the character's job and state allow. */
public class SkillRequestOwnershipTest {

    /** GMS Evan 4th job, 271.5 log "Bright Cube, Bonus Bright Cube.txt" 08:22:37.973: Thunder Dive's grenade */
    private static final String THUNDER_DIVE_GRENADE = "FF FF FF FF 80 FF FF FF 03 01 00 00 63 00 00 00 04 01 00 00 20 03 00 00"
            + " 78 D4 51 01 00 00 00 00 01 04 00 00 00 15 00 00 00 00 00 00 00 00 01 00 00 00 FF FF FF FF";
    private static final int THUNDER_DIVE_GRENADE_SKILL = 22140024;
    /** GMS Ren, 272 log "272 End Bosses.txt" 18:36:18.621: HEXA Plum Blossom Sword: Storm's prepare start */
    private static final String PLUM_BLOSSOM_STORM_PREPARE = "FF FF FF FF 08 D1 9A 09 09 00 00 00 53 E6 35 E7 01 00 00 00"
            + " 00 FF FF FF FF 00 09 05 00 00 00 7C 8D 02 00 00 00 00 AA 53 48 00 FF FF FF FF 00 00 02 00 00 00";
    private static final int PLUM_BLOSSOM_STORM = 161141000;
    private static final int PREPARE_SKILL_OFFSET = 4;
    private static final short REN_LEVEL = 270;
    private static final int SUMMON_OBJECT_ID = 5;
    private static final int SUMMON_LEVEL = 25;
    private static final int SHOOT_OBJ_BODY_AFTER_SKILL = 67;
    private static final int OWNER_ID = 7;
    private static final int LEARNED_LEVEL = 20;
    private static final int CLAIMED_LEVEL = 30;

    private static byte[] withSkill(String hex, int offset, int skillId) {
        byte[] b = Util.getByteArrayByString(hex);
        ByteBuffer.wrap(b).order(ByteOrder.LITTLE_ENDIAN).putInt(offset, skillId);
        return b;
    }

    private static Char charOfJob(JobEnum job) {
        Char chr = mock(Char.class);
        when(chr.getJob()).thenReturn((short) job.getJobId());
        when(chr.isSkillOfAnotherJob(anyInt())).thenCallRealMethod();
        return chr;
    }

    @Test
    public void grenadeOfTheJobReachesTheCooldownCheck() {
        Char chr = charOfJob(JobEnum.EVAN_4);
        SkillHandler.handleUserThrowGrenade(chr, new InPacket(Util.getByteArrayByString(THUNDER_DIVE_GRENADE)));
        verify(chr).payForSkill(eq(THUNDER_DIVE_GRENADE_SKILL), anyInt(), any(), any(), any());
    }

    @Test
    public void grenadeOfAnotherJobIsDropped() {
        Char chr = charOfJob(JobEnum.NIGHT_LORD);
        try (var logs = SettingsRouteFixture.Logs.of(SkillHandler.class.getName())) {
            SkillHandler.handleUserThrowGrenade(chr, new InPacket(Util.getByteArrayByString(THUNDER_DIVE_GRENADE)));
            logs.assertLogged(Level.WARN, "Character 0 threw a grenade of skill " + THUNDER_DIVE_GRENADE_SKILL);
        }
        verify(chr, never()).payForSkill(anyInt(), anyInt(), any(), any(), any());
        verify(chr, never()).getJobHandler();
        verify(chr, never()).getField();
    }

    @Test
    public void prepareOfTheJobStarts() {
        Char chr = charOfJob(JobEnum.REN_4);
        when(chr.getLevel()).thenReturn(REN_LEVEL);
        when(chr.getJobHandler()).thenReturn(mock(Job.class));
        when(chr.getTemporaryStatManager()).thenReturn(mock(TemporaryStatManager.class));
        when(chr.getField()).thenReturn(mock(Field.class));
        SkillHandler.handleUserSkillPrepareStart(chr, new InPacket(Util.getByteArrayByString(PLUM_BLOSSOM_STORM_PREPARE)));
        verify(chr).startCooldownsOn(eq(PLUM_BLOSSOM_STORM), any());
    }

    @Test
    public void prepareOfAnotherJobIsDropped() {
        Char chr = charOfJob(JobEnum.REN_4);
        when(chr.getLevel()).thenReturn(REN_LEVEL);
        byte[] b = withSkill(PLUM_BLOSSOM_STORM_PREPARE, PREPARE_SKILL_OFFSET, Evan.DRAGON_MASTER_2);
        try (var logs = SettingsRouteFixture.Logs.of(SkillHandler.class.getName())) {
            SkillHandler.handleUserSkillPrepareStart(chr, new InPacket(b));
            logs.assertLogged(Level.WARN, "Character 0 started preparing skill " + Evan.DRAGON_MASTER_2);
        }
        verify(chr, never()).startCooldownsOn(anyInt(), any());
        verify(chr, never()).getJobHandler();
        verify(chr, never()).getTemporaryStatManager();
    }

    private static InPacket summonShot(int skillId) {
        ByteBuffer b = ByteBuffer.allocate(Integer.BYTES + 1 + 2 * Integer.BYTES + SHOOT_OBJ_BODY_AFTER_SKILL)
                .order(ByteOrder.LITTLE_ENDIAN);
        b.putInt(SUMMON_OBJECT_ID).put((byte) 0).putInt(skillId).putInt(CLAIMED_LEVEL);
        return new InPacket(b.array());
    }

    private static Char cadenaWithApocalypseCannon(Job job) {
        Char chr = charOfJob(JobEnum.CADENA_4);
        Field field = mock(Field.class);
        Summon summon = mock(Summon.class);
        when(chr.getField()).thenReturn(field);
        when(chr.getJobHandler()).thenReturn(job);
        when(field.getLifeByObjectID(SUMMON_OBJECT_ID)).thenReturn(summon);
        when(summon.getChr()).thenReturn(chr);
        when(summon.getSkillID()).thenReturn(Cadena.APOCALYPSE_CANNON_SUMMON);
        when(summon.getSlv()).thenReturn(SUMMON_LEVEL);
        return chr;
    }

    @Test
    public void summonShotOfItsSkillIsHandledAtTheSummonsLevel() {
        Job job = mock(Job.class);
        Char chr = cadenaWithApocalypseCannon(job);
        SummonedHandler.handleSummonedCreateShootOBj(chr, summonShot(Cadena.APOCALYPSE_CANNON_SHOOTOBJ));
        ArgumentCaptor<ShootObjectSkillInfo> shot = ArgumentCaptor.forClass(ShootObjectSkillInfo.class);
        verify(job).handleShootObj(eq(chr), shot.capture());
        assertEquals(SUMMON_LEVEL, shot.getValue().getSlv());
    }

    @Test
    public void summonShotOfAnotherSkillIsDropped() {
        Job job = mock(Job.class);
        Char chr = cadenaWithApocalypseCannon(job);
        try (var logs = SettingsRouteFixture.Logs.of(SummonedHandler.class.getName())) {
            SummonedHandler.handleSummonedCreateShootOBj(chr, summonShot(Cadena.NOVA_WARRIOR_CADENA));
            logs.assertLogged(Level.WARN, "Character 0 shot skill " + Cadena.NOVA_WARRIOR_CADENA);
        }
        verify(job, never()).handleShootObj(any(), any());
        verify(chr, never()).write(any());
    }

    private static InPacket aura(int skillId, int slv, int ownerId) {
        ByteBuffer b = ByteBuffer.allocate(7 * Integer.BYTES).order(ByteOrder.LITTLE_ENDIAN);
        b.putInt(1).putInt(0).putInt(skillId).putInt(slv).putInt(ownerId).putInt(0).putInt(0);
        return new InPacket(b.array());
    }

    private static Char auraOwner(Job job, TemporaryStatManager memberTsm, boolean auraActive) {
        Char chr = mock(Char.class);
        Char member = mock(Char.class);
        Party party = mock(Party.class);
        TemporaryStatManager tsm = mock(TemporaryStatManager.class);
        when(chr.getId()).thenReturn(OWNER_ID);
        when(chr.getJob()).thenReturn((short) JobEnum.BATTLE_MAGE_4.getJobId());
        when(chr.getField()).thenReturn(mock(Field.class));
        when(chr.getTemporaryStatManager()).thenReturn(tsm);
        when(chr.getJobHandler()).thenReturn(job);
        when(chr.getSkillLevel(BattleMage.DARK_AURA)).thenReturn(LEARNED_LEVEL);
        when(tsm.hasStatBySkillId(BattleMage.DARK_AURA)).thenReturn(auraActive);
        when(chr.getParty()).thenReturn(party);
        when(party.getPartyMembersInSameField(chr)).thenReturn(Set.of(member));
        when(chr.getRectAround(any())).thenReturn(new Rect(-100, -100, 100, 100));
        when(member.getPosition()).thenReturn(new Position(0, 0));
        when(member.getTemporaryStatManager()).thenReturn(memberTsm);
        return chr;
    }

    @Test
    public void activeAuraReachesThePartyAtTheLearnedLevel() {
        GameDataAssume.skills();
        Job job = mock(BattleMage.class);
        TemporaryStatManager memberTsm = mock(TemporaryStatManager.class);
        Char chr = auraOwner(job, memberTsm, true);
        JobSkillHandler.handleBuffIncStackRequest(chr, aura(BattleMage.DARK_AURA, CLAIMED_LEVEL, OWNER_ID));
        verify(job).handleSkill(eq(chr), eq(memberTsm), eq(BattleMage.DARK_AURA), eq(LEARNED_LEVEL), isNull(), isNull());
    }

    @Test
    public void auraTheOwnerDoesNotHaveIsDropped() {
        GameDataAssume.skills();
        Job job = mock(BattleMage.class);
        TemporaryStatManager memberTsm = mock(TemporaryStatManager.class);
        Char chr = auraOwner(job, memberTsm, false);
        try (var logs = SettingsRouteFixture.Logs.of(JobSkillHandler.class.getName())) {
            JobSkillHandler.handleBuffIncStackRequest(chr, aura(BattleMage.DARK_AURA, CLAIMED_LEVEL, OWNER_ID));
            logs.assertLogged(Level.WARN, "Character " + OWNER_ID + " reported an aura of skill " + BattleMage.DARK_AURA);
        }
        verify(job, never()).handleSkill(any(), any(), anyInt(), anyInt(), any(), any());
        verify(memberTsm, never()).removeStatsBySkill(anyInt());
    }
}
