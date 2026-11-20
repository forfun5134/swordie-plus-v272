package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.atom.forceatom.ForceAtom;
import net.swordie.ms.client.character.skills.info.ForceAtomInfo;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.client.jobs.jianghu.MoXuan;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.enums.ForceAtomEnum;
import net.swordie.ms.util.Position;
import org.junit.Assert;
import org.junit.Test;

import java.util.Collections;
import java.util.List;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.mockito.Mockito.mock;

/** Secret Art: Qi Projection as GMS runs it: a counting activation entry and the afterimages it sends every 1.5 s. */
public class MoXuanQiProjectionGoldenTest {

    private static final int PERIOD_MS = 1500;
    private static final int CHAR_ID = 1000001;
    private static final int MOB_ID = 0xD337A5;
    private static final int CREATE_TIME = 0x104FDBFF;

    private static final String STAT_SET_HEAD = "A5000000000000000000000020000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000001"
            + "00000055000000010000005CFB6F0A";

    /** GMS's entry ends in a second value list of one pair (3, 1) whose meaning is not known yet; ours sends it empty. */
    private static String withoutValuePair(String gmsHex) {
        return gmsHex.replace("0000000000000000010000000300000001000000", "000000000000000000000000");
    }

    /** Mo Xuan 3rd Job Skills.txt 10:28:50.520: the toggle's entry starts at 133334 activations, 200000000 ms. */
    @Test
    public void toggleOnStartsTheActivationCount() {
        TemporaryStatManager tsm = new TemporaryStatManager(mock(Char.class));
        MoXuan.putQiProjection(tsm, MoXuan.SECRET_ART_QI_PROJECTION, PERIOD_MS);
        String expected = STAT_SET_HEAD + "D6080200C4D54F100000000000C2EB0B00"
                + "00000000000000010000000300000001"
                + "00000000000000000000000101010000"
                + "00000001FFFFFFFF";
        PacketBytes.assertStatSet(withoutValuePair(expected), WvsContext.temporaryStatSet(tsm),
                PacketBytes.indieEntry(MoXuan.SECRET_ART_QI_PROJECTION, 133334));
    }

    /** 10:28:50.576: each activation sends the same entry one lower, without the new-buff effect. */
    @Test
    public void activationSendsTheEntryOneLower() {
        TemporaryStatManager tsm = new TemporaryStatManager(mock(Char.class));
        MoXuan.putQiProjection(tsm, MoXuan.SECRET_ART_QI_PROJECTION, PERIOD_MS);
        WvsContext.temporaryStatSet(tsm);
        Assert.assertTrue(MoXuan.countActivation(tsm, MoXuan.SECRET_ART_QI_PROJECTION));
        String expected = STAT_SET_HEAD + "D5080200C4D54F105800000000C2EB0B00"
                + "00000000000000010000000300000001"
                + "00000000000000000000000001010000"
                + "00000001FFFFFFFF";
        PacketBytes.assertStatSet(withoutValuePair(expected), WvsContext.temporaryStatSet(tsm),
                PacketBytes.indieEntry(MoXuan.SECRET_ART_QI_PROJECTION, 133333));
    }

    @Test
    public void noActivationOnceTheToggleIsOff() {
        TemporaryStatManager tsm = new TemporaryStatManager(mock(Char.class));
        Assert.assertFalse(MoXuan.countActivation(tsm, MoXuan.SECRET_ART_QI_PROJECTION));
    }

    /** 10:28:52.087: four afterimages (bulletCount) at the one enemy in range, listed once per hit (attackCount). */
    @Test
    public void afterimagesGoAtTheEnemiesInRange() {
        ForceAtomEnum fae = ForceAtomEnum.QI_PROJECTION;
        List<ForceAtomInfo> infos = List.of(
                new ForceAtomInfo(2, fae.getInc(), 43, 4, 350, 0, CREATE_TIME, 0, 0, new Position()),
                new ForceAtomInfo(3, fae.getInc(), 43, 3, 118, 0, CREATE_TIME, 0, 0, new Position()),
                new ForceAtomInfo(4, fae.getInc(), 44, 3, 253, 0, CREATE_TIME, 0, 0, new Position()),
                new ForceAtomInfo(5, fae.getInc(), 44, 4, 98, 0, CREATE_TIME, 0, 0, new Position()));
        ForceAtom fa = new ForceAtom(CHAR_ID, fae, Collections.nCopies(4, MOB_ID),
                MoXuan.SECRET_ART_QI_PROJECTION_ATTACK, infos);
        assertBytes("59030041420F003C0000000104000000"
                        + "A537D300A537D300A537D300A537D300"
                        + "63FB6F0A010200000000000000010000"
                        + "002B000000040000005E010000000000"
                        + "000000000000000000FFDB4F10000000"
                        + "00000000000000000000010300000000"
                        + "000000010000002B0000000300000076"
                        + "000000000000000000000000000000FF"
                        + "DB4F1000000000000000000000000000"
                        + "010400000000000000010000002C0000"
                        + "0003000000FD00000000000000000000"
                        + "0000000000FFDB4F1000000000000000"
                        + "00000000000001050000000000000001"
                        + "0000002C000000040000006200000000"
                        + "0000000000000000000000FFDB4F1000"
                        + "00000000000000000000000000",
                FieldPacket.createForceAtom(fa));
    }
}
