package net.swordie.ms.handlers.input;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.items.ItemBuffs;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.client.jobs.Job;
import net.swordie.ms.client.jobs.adventurer.Kinesis;
import net.swordie.ms.client.jobs.adventurer.magician.Bishop;
import net.swordie.ms.client.jobs.legend.Evan;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.handlers.boss.PapulatusHandler;
import net.swordie.ms.handlers.item.ItemHandler;
import net.swordie.ms.handlers.life.MobHandler;
import net.swordie.ms.handlers.life.SummonedHandler;
import net.swordie.ms.handlers.user.JobSkillHandler;
import net.swordie.ms.handlers.user.SkillHandler;
import net.swordie.ms.handlers.user.UserHandler;
import net.swordie.ms.handlers.user.UserStatHandler;
import net.swordie.ms.handlers.user.ZeroHandler;
import net.swordie.ms.life.Summon;
import net.swordie.ms.mockutil.SettingsRouteFixture;
import net.swordie.ms.util.Util;
import net.swordie.ms.world.field.Field;
import org.apache.logging.log4j.Level;
import org.junit.Assert;
import org.junit.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Arrays;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Requests a modified client can send: each must be refused with nothing changed. */
public class BadRequestTest {

    /** GMS Evan, 271.5 log "Bright Cube, Bonus Bright Cube.txt" 08:40:12.582: the reply to CREATE_AREA_DOT_INFO after Return Flame */
    private static final String RETURN_FLAME_TILE_AREA_DOT_REQUEST =
            "01 00 00 00 ED 49 52 01 00 00 00 00 01 00 AD 02 00 00 BD FA FF FF E7 05 00 00 BD FA FF FF FF FF FF FF";

    private static final int MORPH_POTION = 2213045;

    private static InPacket packet(int... ints) {
        ByteBuffer b = ByteBuffer.allocate(ints.length * 4 + 64).order(ByteOrder.LITTLE_ENDIAN);
        for (int i : ints) {
            b.putInt(i);
        }
        return new InPacket(Arrays.copyOf(b.array(), b.position()));
    }

    private static InPacket packet(byte[] head, byte[] tail) {
        byte[] all = Arrays.copyOf(head, head.length + tail.length);
        System.arraycopy(tail, 0, all, head.length, tail.length);
        return new InPacket(all);
    }

    private static InPacket packet(byte[] a, byte[] b, byte[] c) {
        return packet(concat(a, b), c);
    }

    private static byte[] concat(byte[] a, byte[] b) {
        byte[] all = Arrays.copyOf(a, a.length + b.length);
        System.arraycopy(b, 0, all, a.length, b.length);
        return all;
    }

    private static byte[] ints(int... ints) {
        ByteBuffer b = ByteBuffer.allocate(ints.length * 4).order(ByteOrder.LITTLE_ENDIAN);
        for (int i : ints) {
            b.putInt(i);
        }
        return b.array();
    }

    @Test
    public void itemBuffCancelNamingNoItemRemovesNothing() {
        Char chr = mock(Char.class);
        TemporaryStatManager tsm = mock(TemporaryStatManager.class);
        when(chr.getTemporaryStatManager()).thenReturn(tsm);
        ItemHandler.handleUserStatChangeItemCancelRequest(chr, packet(-5));
        verify(tsm, never()).removeStatsBySkill(anyInt());
        verify(tsm, never()).sendResetStatPacket();
    }

    @Test
    public void itemBuffCancelTakesNoSkillBuffAndNoGarbage() {
        Char chr = mock(Char.class);
        TemporaryStatManager tsm = new TemporaryStatManager(chr);
        when(chr.getTemporaryStatManager()).thenReturn(tsm);
        tsm.putCharacterStatValue(CharacterTemporaryStat.Speed, new Option(10, Bishop.ADV_BLESSING, 60));
        tsm.putCharacterStatValue(CharacterTemporaryStat.Morph, new Option(ItemBuffs.reasonOf(MORPH_POTION), 600));
        for (int bad : new int[]{Bishop.ADV_BLESSING, -Bishop.ADV_BLESSING, MORPH_POTION, 0, -1,
                ItemBuffs.reasonOf(MORPH_POTION + 1), Integer.MIN_VALUE, Integer.MAX_VALUE}) {
            ItemHandler.handleUserStatChangeItemCancelRequest(chr, packet(bad));
            Assert.assertTrue(tsm.hasStat(CharacterTemporaryStat.Speed));
            Assert.assertTrue(tsm.hasStat(CharacterTemporaryStat.Morph));
        }
        ItemHandler.handleUserStatChangeItemCancelRequest(chr, packet());
        Assert.assertTrue(tsm.hasStat(CharacterTemporaryStat.Morph));
    }

    @Test
    public void hyperStatPresetSwitchOutOfRangeCostsNothing() {
        for (int bad : new int[]{-1, 99}) {
            Char chr = mock(Char.class);
            when(chr.getMoney()).thenReturn(Long.MAX_VALUE);
            UserStatHandler.handleUserHyperskillPresetRequest(chr, packet(0, bad));
            verify(chr, never()).deductMoney(anyLong(), any());
        }
    }

    @Test
    public void hyperStatPresetResetOutOfRangeCostsNothing() {
        Char chr = mock(Char.class);
        when(chr.getMoney()).thenReturn(Long.MAX_VALUE);
        UserStatHandler.handleUserHyperStatSkillResetRequest(chr, packet(0, 7));
        verify(chr, never()).deductMoney(anyLong(), any());
    }

    @Test
    public void chairNotInTheBagIsRefused() {
        Char chr = mock(Char.class);
        when(chr.hasItem(3010000)).thenReturn(false);
        InPacket in = packet(ints(100000000, 3010000, 0), new byte[]{0}, ints(-1, 0, 0));
        UserHandler.handleUserPortableChairSitRequest(chr, in);
        verify(chr, never()).sit(any());
        verify(chr).dispose();
    }

    @Test
    public void summonOfAnotherPlayerCannotBeHit() {
        Char chr = mock(Char.class);
        Char owner = mock(Char.class);
        Field field = mock(Field.class);
        Summon summon = mock(Summon.class);
        Client c = mock(Client.class);
        when(c.getChr()).thenReturn(chr);
        when(chr.getField()).thenReturn(field);
        when(field.getLifeByObjectID(5)).thenReturn(summon);
        when(summon.getChr()).thenReturn(owner);
        InPacket in = packet(ints(5), new byte[]{-2}, ints(1000));
        SummonedHandler.handleSummonedHit(c, in);
        verify(summon, never()).onHit(anyInt(), anyInt());
    }

    @Test
    public void tweezerReleaseOutsidePapulatusSendsNothing() {
        Char chr = mock(Char.class);
        Field field = mock(Field.class);
        when(chr.getField()).thenReturn(field);
        when(field.getId()).thenReturn(100000000);
        PapulatusHandler.handlePapulatusTweezerRelease(chr, packet(3));
        verify(field, never()).broadcastPacket(any());
    }

    @Test
    public void demianNodeEndForNoSwordIsIgnored() {
        Char chr = mock(Char.class);
        Field field = mock(Field.class);
        when(chr.getField()).thenReturn(field);
        MobHandler.handleDemianObjectNodeEnd(chr, packet(12345));
    }

    @Test
    public void zeroEgoCheckWithUnknownInventoryTypeIsIgnored() {
        Char chr = mock(Char.class);
        ZeroHandler.handleEgoEquipCheckUpdateItemRequest(chr, packet(77, 1, 88, 1, 0));
        verify(chr, never()).write(any());
    }

    @Test
    public void psychicLockPathOfASkillNotOwnedIsNotBroadcast() {
        Char chr = mock(Char.class);
        Field field = mock(Field.class);
        when(chr.getField()).thenReturn(field);
        when(chr.hasSkill(anyInt())).thenReturn(false);
        JobSkillHandler.handleResetPathPsychicLock(chr, packet(1));
        verify(field, never()).broadcastPacket(any(), any());
    }

    @Test
    public void areaDotOfASkillWithoutLevelIsIgnored() {
        Char chr = mock(Char.class);
        when(chr.getSkillLevel(anyInt())).thenReturn(0);
        InPacket in = packet(ints(0, Evan.RETURN_FLAME_TILE, 0), new byte[]{0, 0});
        SkillHandler.handleUserCreateAreaDoTRequest(chr, in);
        verify(chr, never()).getJobHandler();
    }

    @Test
    public void areaDotOfASkillTheRequestIsNotForIsDropped() {
        for (int skillId : new int[]{Evan.BLESSING_OF_THE_ONYX, Evan.SUMMON_ONYX_DRAGON}) {
            Char chr = mock(Char.class);
            when(chr.getSkillLevel(anyInt())).thenReturn(30);
            InPacket in = packet(ints(1, skillId, 0), new byte[]{0, 0});
            try (var logs = SettingsRouteFixture.Logs.of(SkillHandler.class.getName())) {
                SkillHandler.handleUserCreateAreaDoTRequest(chr, in);
                logs.assertLogged(Level.WARN, "Character 0 asked for an area DoT of skill " + skillId);
            }
            verify(chr, never()).getJobHandler();
            verify(chr, never()).getTemporaryStatManager();
            verify(chr, never()).getField();
            verify(chr, never()).write(any());
        }
    }

    @Test
    public void returnFlameTileAreaDotReachesTheJobHandler() {
        Char chr = mock(Char.class);
        Job job = mock(Job.class);
        TemporaryStatManager tsm = mock(TemporaryStatManager.class);
        when(chr.getJobHandler()).thenReturn(job);
        when(chr.getTemporaryStatManager()).thenReturn(tsm);
        when(chr.getSkillLevel(Evan.RETURN_FLAME_TILE)).thenReturn(30);
        InPacket in = new InPacket(Util.getByteArrayByString(RETURN_FLAME_TILE_AREA_DOT_REQUEST));
        SkillHandler.handleUserCreateAreaDoTRequest(chr, in);
        verify(job).handleSkill(eq(chr), eq(tsm), eq(Evan.RETURN_FLAME_TILE), eq(30), any(), any());
    }

    @Test
    public void psychicAreaOfAnOwnedBuffIsDropped() {
        Char chr = mock(Char.class);
        Field field = mock(Field.class);
        when(chr.getField()).thenReturn(field);
        when(chr.hasSkill(anyInt())).thenReturn(true);
        when(chr.getSkillLevel(anyInt())).thenReturn(30);
        InPacket in = packet(ints(0, 0, 0, 0, Kinesis.MENTAL_OVERDRIVE), new byte[]{1, 0}, new byte[25]);
        try (var logs = SettingsRouteFixture.Logs.of(JobSkillHandler.class.getName())) {
            JobSkillHandler.handleCreateKinesisPsychicArea(chr, in);
            logs.assertLogged(Level.WARN, "Character 0 asked for a psychic area of skill " + Kinesis.MENTAL_OVERDRIVE);
        }
        verify(chr, never()).getJobHandler();
        verify(chr, never()).addPsychicArea(anyInt(), any());
        verifyNoInteractions(field);
    }
}
