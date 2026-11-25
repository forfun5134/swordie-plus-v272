package net.swordie.ms.client.jobs.flora;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.SkillStat;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.PacketBytes;
import net.swordie.ms.handlers.user.JobSkillHandler;
import net.swordie.ms.life.Summon;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.world.field.Field;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.CrystalChargeBuffIcon;
import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static net.swordie.ms.connection.packet.UserLocal.stackOverTimeSkillTickResult;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Crystal Battery as GMS 272 runs it (gms-1121-friend-classes Illium.txt, Crystal Battery III): the client asks every
 * second (In 1014, 152100010), the crystal gains s3 and GMS answers with the charge (UPGRADE_STAGE 2, EFFECT 2) and Out
 * 595; a new form adds the crystal skills reached (STATE_CHANGED 2) and EFFECT 3; the tick that fills it gives the
 * 300 s icon and the stack result instead of 595.
 */
public class IlliumCrystalBatteryTest {

    private static final int CHR_ID = 0x0095E006;
    private static final int CRYSTAL_OID = 0x000663F1;
    private static final int[] BATTERY_III_FORMS = {30, 60, 90, 150};

    private MockedStatic<SkillData> skills;
    private Char chr;
    private Field field;
    private TemporaryStatManager tsm;
    private Summon crystal;
    private Illium illium;
    private final List<OutPacket> broadcast = new ArrayList<>();
    private final List<OutPacket> written = new ArrayList<>();

    private static SkillInfo battery(int s3, int... forms) {
        SkillInfo si = mock(SkillInfo.class);
        SkillStat[] stats = {SkillStat.x, SkillStat.y, SkillStat.z, SkillStat.u};
        for (int i = 0; i < forms.length; i++) {
            when(si.getValue(eq(stats[i]), anyInt())).thenReturn(forms[i]);
        }
        when(si.getValue(eq(SkillStat.s3), anyInt())).thenReturn(s3);
        when(si.getValue(eq(SkillStat.time), anyInt())).thenReturn(300);
        return si;
    }

    @Before
    public void setUp() {
        SkillInfo batteryIii = battery(3, BATTERY_III_FORMS);
        SkillInfo batteryIi = battery(1, 30, 60, 150);
        skills = mockStatic(SkillData.class);
        skills.when(() -> SkillData.getSkillInfoById(Illium.CRYSTAL_BATTERY_III)).thenReturn(batteryIii);
        skills.when(() -> SkillData.getSkillInfoById(Illium.CRYSTAL_BATTERY_II)).thenReturn(batteryIi);
        chr = mock(Char.class);
        field = mock(Field.class);
        tsm = mock(TemporaryStatManager.class);
        when(chr.getId()).thenReturn(CHR_ID);
        when(chr.getField()).thenReturn(field);
        when(chr.getTemporaryStatManager()).thenReturn(tsm);
        when(chr.getSkillLevel(anyInt())).thenReturn(1);
        doAnswer(i -> written.add(i.getArgument(0))).when(chr).write(any(OutPacket.class));
        doAnswer(i -> broadcast.add(i.getArgument(0))).when(field).broadcastPacket(any(OutPacket.class));
        crystal = new Summon(-1);
        crystal.setChr(chr);
        crystal.setObjectId(CRYSTAL_OID);
        crystal.setSkillID(Illium.DEPLOY_CRYSTAL);
        when(field.getSummons()).thenReturn(Set.of(crystal));
        illium = new Illium(chr);
        when(chr.getJobHandler()).thenReturn(illium);
    }

    @After
    public void tearDown() {
        skills.close();
    }

    private void learn(int battery) {
        when(chr.hasSkill(battery)).thenReturn(true);
    }

    private void charge(int count) {
        crystal.setCount(count);
        crystal.setState(Illium.getCrystalState(count, BATTERY_III_FORMS));
    }

    private static InPacket tick() {
        return new InPacket(ByteBuffer.allocate(12).order(ByteOrder.LITTLE_ENDIAN)
                .putInt(Illium.CRYSTAL_BATTERY).putInt(0x0838DB96).putInt(-1).array());
    }

    @Test
    public void tickAddsThreeWithBatteryIiiLikeGms() {
        learn(Illium.CRYSTAL_BATTERY_III);
        JobSkillHandler.handleCrystalBatteryChargeRequest(chr, tick());
        Assert.assertEquals(2, broadcast.size());
        assertBytes("B106 06E09500 F1630600 02000000 03000000 00000000", broadcast.get(0));
        assertBytes("AF06 06E09500 F1630600 02000000", broadcast.get(1));
        Assert.assertEquals(1, written.size());
        assertBytes("5302 00 01 01000000 AADC1009 00000000 FFFFFFFF", written.get(0));
    }

    @Test
    public void firstTickResultMatchesGms() {
        // S>C 595 at 22:09:49.708, the answer to the crystal's first In 1014
        assertBytes("5302 00 01 01000000 AADC1009 00000000 FFFFFFFF",
                stackOverTimeSkillTickResult(Illium.CRYSTAL_BATTERY));
    }

    @Test
    public void thirtyChargesShowTheFirstFormLikeGms() {
        learn(Illium.CRYSTAL_BATTERY_III);
        charge(27);
        illium.chargeCrystalByBattery(Illium.CRYSTAL_BATTERY);
        Assert.assertEquals(3, broadcast.size());
        assertBytes("AA06 06E09500 F1630600 02000000 01000000 01000000 01000000", broadcast.get(0));
        assertBytes("B106 06E09500 F1630600 02000000 1E000000 01000000", broadcast.get(1));
        assertBytes("AF06 06E09500 F1630600 03000000 00000000", broadcast.get(2));
    }

    @Test
    public void ninetyChargesReachDeusWithBatteryIii() {
        learn(Illium.CRYSTAL_BATTERY_III);
        charge(87);
        illium.chargeCrystalByBattery(Illium.CRYSTAL_BATTERY);
        assertBytes("B106 06E09500 F1630600 02000000 5A000000 03000000", broadcast.get(1));
    }

    @Test
    public void fullChargeListsTheUnusedSkillsGivesTheIconAndClosesTheStackLikeGms() {
        learn(Illium.CRYSTAL_BATTERY_III);
        charge(147);
        illium.crystalSkillMap.put(Illium.CRYSTAL_SKILL_ID_VORTEX_OF_LIGHT, false);
        illium.crystalSkillMap.put(Illium.CRYSTAL_SKILL_ID_RESONANCE, false);
        illium.chargeCrystalByBattery(Illium.CRYSTAL_BATTERY);
        assertBytes("AA06 06E09500 F1630600 02000000 04000000 01000000 00000000 02000000 00000000"
                + " 03000000 01000000 04000000 01000000", broadcast.get(0));
        assertBytes("B106 06E09500 F1630600 02000000 96000000 04000000", broadcast.get(1));
        assertBytes("AF06 06E09500 F1630600 03000000 00000000", broadcast.get(2));
        ArgumentCaptor<Option> icon = ArgumentCaptor.forClass(Option.class);
        verify(tsm).putCharacterStatValue(eq(CrystalChargeBuffIcon), icon.capture());
        Assert.assertEquals(Illium.CRYSTAL_BATTERY_III, icon.getValue().rOption);
        Assert.assertEquals(300, icon.getValue().tOption);
        assertBytes("5202 AADC1009 01 FFFFFFFF", written.get(written.size() - 1));
    }

    @Test
    public void aFullCrystalOnlyClosesTheStack() {
        learn(Illium.CRYSTAL_BATTERY_III);
        charge(150);
        illium.chargeCrystalByBattery(Illium.CRYSTAL_BATTERY);
        Assert.assertTrue(broadcast.isEmpty());
        verify(tsm, never()).putCharacterStatValue(eq(CrystalChargeBuffIcon), any(Option.class));
        Assert.assertEquals(1, written.size());
        assertBytes("5202 AADC1009 01 FFFFFFFF", written.get(0));
    }

    @Test
    public void flashCrystalBatteryFillsTheCrystal() {
        learn(Illium.CRYSTAL_BATTERY_III);
        SkillInfo flash = mock(SkillInfo.class);
        when(flash.getValue(eq(SkillStat.time), anyInt())).thenReturn(30);
        skills.when(() -> SkillData.getSkillInfoById(Illium.FLASH_CRYSTAL_BATTERY)).thenReturn(flash);
        Skill flashSkill = mock(Skill.class);
        when(chr.getSkill(Illium.FLASH_CRYSTAL_BATTERY)).thenReturn(flashSkill);
        charge(12);
        illium.handleSkill(chr, tsm, Illium.FLASH_CRYSTAL_BATTERY, 30, null, null);
        Assert.assertEquals(150, crystal.getCount());
        Assert.assertTrue(broadcast.stream().anyMatch(p -> PacketBytes.hex(p).replace(" ", "")
                .equals("B10606E09500F16306000200000096000000" + "04000000")));
        verify(tsm).putCharacterStatValue(eq(CrystalChargeBuffIcon), any(Option.class));
    }

    @Test
    public void flashCrystalBatteryWithoutACrystalOnlyGivesTheBuff() {
        learn(Illium.CRYSTAL_BATTERY_III);
        SkillInfo flash = mock(SkillInfo.class);
        when(flash.getValue(eq(SkillStat.time), anyInt())).thenReturn(30);
        skills.when(() -> SkillData.getSkillInfoById(Illium.FLASH_CRYSTAL_BATTERY)).thenReturn(flash);
        when(chr.getSkill(Illium.FLASH_CRYSTAL_BATTERY)).thenReturn(mock(Skill.class));
        when(field.getSummons()).thenReturn(Set.of());
        illium.handleSkill(chr, tsm, Illium.FLASH_CRYSTAL_BATTERY, 30, null, null);
        Assert.assertTrue(broadcast.isEmpty());
        verify(tsm, never()).putCharacterStatValue(eq(CrystalChargeBuffIcon), any(Option.class));
    }

    @Test
    public void batteryIiAddsOneAndHasNoDeusForm() {
        learn(Illium.CRYSTAL_BATTERY_II);
        crystal.setCount(89);
        crystal.setState(Illium.CRYSTAL_SKILL_ID_RESONANCE);
        illium.chargeCrystalByBattery(Illium.CRYSTAL_BATTERY);
        assertBytes("B106 06E09500 F1630600 02000000 5A000000 02000000", broadcast.get(0));
    }
}
