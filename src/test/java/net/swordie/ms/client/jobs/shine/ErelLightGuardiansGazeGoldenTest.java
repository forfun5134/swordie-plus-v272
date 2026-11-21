package net.swordie.ms.client.jobs.shine;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.MobAttackInfo;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.client.character.skills.temp.V271LocalStatsReader;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.header.OutHeader;
import org.junit.Assert;
import org.junit.Test;
import org.mockito.ArgumentCaptor;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.List;

import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.ShineWarriorEternalGuardian;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

/**
 * Guardian's Gaze counts the hits Roan attacks land, as GMS v272 (Erel Light.txt 19:01:08.868 cast n 1, 30 s; 19:01:16.559
 * SHINE Sting of Roan on one boss, 13 hits: n 14, the time left of the 30 s).
 */
public class ErelLightGuardiansGazeGoldenTest {

    private static final String GMS_AFTER_STING = "0000000000000000000000000000000000000000000000000000000000000000"
            + "0000000000000000000000000000000000000000000000000000000000000000"
            + "0000000000000000000000000000000000000000000000000000000000000000"
            + "0000000000000000000000000000000000000000000000000000000000000000"
            + "0000000000000000100000000000000000000000000000000000000000000000"
            + "0e00a1afd7172457000000000000000000000000000000000000000100000000"
            + "000000000101000000000019ffffffff";
    private static final int OPCODE_BYTES = 2;
    private static final int CAST_COUNT = 1;
    private static final int GAZE_MS = 30_000;
    private static final int STING_HITS = 13;
    private static final int DESTRUCTION_HITS = 8;
    private static final int DESTRUCTION_MOBS = 14;
    private static final int COUNT_BYTES = Short.BYTES;
    private static final int TIME_AT = V271LocalStatsReader.MASK_BYTES + COUNT_BYTES + Integer.BYTES;
    /** The count of the character's buffs, five bytes from the end. */
    private static final int BUFF_COUNT_FROM_END = 5;

    private static AttackInfo attackOnOneMob(int hits) {
        AttackInfo attack = new AttackInfo();
        MobAttackInfo mob = new MobAttackInfo();
        mob.damages = new long[hits];
        attack.mobAttackInfo = new ArrayList<>(List.of(mob));
        return attack;
    }

    private static TemporaryStatManager castGaze(Char chr) {
        TemporaryStatManager tsm = new TemporaryStatManager(chr);
        Option cast = new Option(CAST_COUNT, ErelLight.GUARDIANS_GAZE, GAZE_MS);
        cast.setInMillis(true);
        cast.xOption = 1;
        tsm.putCharacterStatValue(ShineWarriorEternalGuardian, cast, true);
        return tsm;
    }

    private static byte[] lastStatSet(Char chr) {
        ArgumentCaptor<OutPacket> sent = ArgumentCaptor.forClass(OutPacket.class);
        verify(chr, atLeastOnce()).write(sent.capture());
        byte[] last = null;
        for (OutPacket packet : sent.getAllValues()) {
            byte[] data = packet.getData();
            int op = (data[0] & 0xff) | ((data[1] & 0xff) << 8);
            if (op == OutHeader.TEMPORARY_STAT_SET.getValue()) {
                last = Arrays.copyOfRange(data, OPCODE_BYTES, data.length);
            }
        }
        Assert.assertNotNull("no buff packet", last);
        return last;
    }

    private static String comparable(byte[] body) {
        byte[] b = body.clone();
        Arrays.fill(b, TIME_AT, TIME_AT + Integer.BYTES, (byte) 0);
        b[b.length - BUFF_COUNT_FROM_END] = 0;
        return HexFormat.of().formatHex(b);
    }

    @Test
    public void aStingOnOneBossAddsItsThirteenHitsAsGms() {
        Char chr = mock(Char.class);
        TemporaryStatManager tsm = castGaze(chr);
        ErelLight.countGuardiansGaze(tsm, attackOnOneMob(STING_HITS));
        byte[] body = lastStatSet(chr);
        V271LocalStatsReader.checkSetPacket(body);
        Assert.assertEquals(comparable(HexFormat.of().parseHex(GMS_AFTER_STING)), comparable(body));
        int left = ByteBuffer.wrap(body, TIME_AT, Integer.BYTES).order(ByteOrder.LITTLE_ENDIAN).getInt();
        Assert.assertTrue("time left " + left, left > 0 && left <= GAZE_MS);
    }

    @Test
    public void destructionOnManyEnemiesAddsOneEnemysHitsAsGms() {
        Char chr = mock(Char.class);
        TemporaryStatManager tsm = castGaze(chr);
        AttackInfo attack = attackOnOneMob(DESTRUCTION_HITS);
        for (int i = 1; i < DESTRUCTION_MOBS; i++) {
            MobAttackInfo mob = new MobAttackInfo();
            mob.damages = new long[DESTRUCTION_HITS];
            attack.mobAttackInfo.add(mob);
        }
        ErelLight.countGuardiansGaze(tsm, attack);
        Assert.assertEquals(CAST_COUNT + DESTRUCTION_HITS, tsm.getOption(ShineWarriorEternalGuardian).nOption);
    }

    @Test
    public void anAttackThatHitsNothingSendsNothing() {
        Char chr = mock(Char.class);
        TemporaryStatManager tsm = castGaze(chr);
        ErelLight.countGuardiansGaze(tsm, new AttackInfo());
        Assert.assertEquals(CAST_COUNT, tsm.getOption(ShineWarriorEternalGuardian).nOption);
    }

    @Test
    public void nothingCountsWithoutTheGaze() {
        Char chr = mock(Char.class);
        TemporaryStatManager tsm = new TemporaryStatManager(chr);
        ErelLight.countGuardiansGaze(tsm, attackOnOneMob(STING_HITS));
        Assert.assertFalse(tsm.hasStat(ShineWarriorEternalGuardian));
    }
}
