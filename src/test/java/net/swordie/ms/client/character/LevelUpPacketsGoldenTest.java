package net.swordie.ms.client.character;

import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.enums.Stat;
import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.Map;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.junit.Assert.assertEquals;

/** GMS v272 packets of an EXP level-up (2026-11-11 2234 Channel 1, the Lethe's Lv. 10 to 11 at 22:36:14.516). */
public class LevelUpPacketsGoldenTest {

    @Test
    public void everyLevelSendsTheLevelRecord() {
        assertBytes("B500" + "01" + "642D0000" + "01" + "0100" + "30",
                WvsContext.message(MessagePacket.questRecordMessage(LevelUpRecords.levelRecord())));
    }

    @Test
    public void everyLevelSendsTheHonorExp() {
        assertBytes("4201" + "00000000", WvsContext.characterHonorExp(0));
    }

    @Test
    public void theLevelsStatsGoOutOnceAfterTheLastLevel() {
        ExtendSP sp = new ExtendSP(1);
        sp.setSpToJobLevel(1, 3);
        Map<Stat, Object> stats = new HashMap<>();
        stats.put(Stat.level, 11);
        stats.put(Stat.hp, 4450);
        stats.put(Stat.mhp, 250);
        stats.put(Stat.mp, 4495);
        stats.put(Stat.mmp, 395);
        stats.put(Stat.ap, (short) 0);
        stats.put(Stat.sp, sp);
        stats.put(Stat.exp, 0L);
        assertBytes("A400" + "000001" + "10FC010000000000" + "0B000000" + "62110000" + "FA000000" + "8F110000"
                + "8B010000" + "0000" + "01" + "01" + "03000000" + "0000000000000000" + "00" + "00",
                WvsContext.statChanged(new Char(), stats));
    }

    /** 22:38:37.882: the level-up minute record, quest-ex 15710, with the first level of the level-up. */
    @Test
    public void theLevelUpMinuteRecord() {
        String value = LevelUpRecords.lastTimeValue(LocalDateTime.of(2026, 11, 12, 6, 38, 37));
        assertBytes("B500" + "0D" + "5E3D0000" + "1700" + HexFormat.of().withUpperCase().formatHex(
                "lasttime=26/11/12/06/38".getBytes(StandardCharsets.US_ASCII)),
                WvsContext.message(MessagePacket.questRecordExMessage(LevelUpRecords.LAST_TIME_RECORD, value)));
    }

    /** 22:51:21.732 (Lv. 47-51: 0, 0, 0, +700, +700), 22:56:14.739 (Lv. 60 +800), 23:13:59.562 (Lv. 100 +1,200). */
    @Test
    public void honorExpPerLevelFromLevel50() {
        assertEquals(0, LevelUpRecords.honorFor(49));
        assertEquals(700, LevelUpRecords.honorFor(50));
        assertEquals(700, LevelUpRecords.honorFor(59));
        assertEquals(800, LevelUpRecords.honorFor(60));
        assertEquals(1200, LevelUpRecords.honorFor(100));
        assertEquals(2200, LevelUpRecords.honorFor(200));
    }

    /** 22:36:03.556: a level-up to Lv. 2 carries no AP, SP or DEX (mask 0x13C50). */
    @Test
    public void earlyLevelsSendNoApOrSp() {
        Map<Stat, Object> stats = new HashMap<>();
        stats.put(Stat.level, 2);
        stats.put(Stat.str, (short) 17);
        stats.put(Stat.hp, 4270);
        stats.put(Stat.mhp, 70);
        stats.put(Stat.mp, 4144);
        stats.put(Stat.mmp, 44);
        stats.put(Stat.exp, 0L);
        assertBytes("A400" + "00000150" + "3C0100000000" + "00" + "02000000" + "1100" + "AE100000" + "46000000"
                + "30100000" + "2C000000" + "0000000000000000" + "00" + "00", WvsContext.statChanged(new Char(), stats));
    }
}
