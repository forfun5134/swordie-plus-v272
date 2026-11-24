package net.swordie.ms.client.jobs.sengoku;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.SkillStat;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.PacketBytes;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.util.Position;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.SkillAreaActor;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;

/**
 * Heart-Wreck Talisman's talisman as GMS sends it on the cast (session.txt 20:30:59.525, object 0x24): the client
 * attacks from it with 42121023 (20:31:00.535, 20:31:01.550, 20:31:02.578), and GMS sends its end flag 4.7 s after the
 * create (20:31:04.235). Level 10 at (93, 2), facing left as the cast's skill-use info type 7 says. The field time
 * (slot 12) is blanked.
 */
public class KannaHeartWreckAreaGoldenTest {

    private static final int GMS_KANNA = 0x00506F0F;
    private static final int GMS_USER = 0x04C064A0;
    private static final int LEVEL = 10;
    private static final long LASTS_MS = 3960;
    private static final String HEADER = "B803";
    private static final String GMS_OBJECT = "24000000";
    private static final String GMS_CREATE = "0B2400000099D12D35030001000000000000000000020000000000000000000300000000000000000004000000000000"
            + "0000000500000000000000803F060000000700000000000000000008000000BA4200000040090000000000000000000A"
            + "00000000000B00000000000C00143300000D00000000000E00000F00001000A064C0040F6F5000110001120001130000"
            + "14002AB7820215000A00000016000000000017000000803F1800000000001900000040401A00011B00B81E85EB51B8EE"
            + "3F1C00011D00001E00030000001F007DD0673FD905DE760000000000";
    private static final String SLOT_11 = "0B0000000000";
    private static final int TICK_AT = (HEADER + "0B" + GMS_OBJECT + "99D12D350300").length();

    private Field field;
    private Char kanna;
    private final List<OutPacket> sent = new ArrayList<>();
    private SkillAreaActor area;

    private static SkillInfo heartWreck() {
        SkillInfo si = new SkillInfo();
        si.setSkillId(Kanna.HEART_WRECK_TALISMAN);
        si.setRootId(Kanna.HEART_WRECK_TALISMAN / 10000);
        si.setMaxLevel(LEVEL);
        si.getSkillStatInfo().put(SkillStat.time, "3");
        si.getSkillStatInfo().put(SkillStat.subTime, "1000");
        si.getSkillStatInfo().put(SkillStat.attackDelay, "960");
        return si;
    }

    @Before
    public void kannaCasts() {
        field = new Field(0);
        kanna = spy(new Char());
        Client client = mock(Client.class);
        doAnswer(i -> sent.add(i.getArgument(0))).when(client).write(any(OutPacket.class));
        doReturn(client).when(kanna).getClient();
        doReturn(GMS_KANNA).when(kanna).getId();
        doReturn(GMS_USER).when(kanna).getUserId();
        doReturn(field).when(kanna).getField();
        field.getChars().add(kanna);
        area = SkillAreaActor.spawn(kanna, Kanna.heartWreckArea(Kanna.HEART_WRECK_TALISMAN, heartWreck(), LEVEL),
                LEVEL, new Position(93, 2), 1);
    }

    @After
    public void destroy() {
        area.end();
    }

    private static String blankTick(String hex) {
        int slot12 = hex.indexOf(SLOT_11 + "0C00", TICK_AT) + SLOT_11.length();
        return hex.substring(0, slot12 + 4) + "XXXXXXXX" + hex.substring(slot12 + 12);
    }

    @Test
    public void theCastLeavesTheTalismanGmsSends() {
        Assert.assertEquals(1, sent.size());
        Assert.assertEquals(OutHeader.FIELD_ACTOR_REPLICATION.getValue(), sent.get(0).getHeader());
        String gms = (HEADER + GMS_CREATE)
                .replace("0B" + GMS_OBJECT, "0B" + String.format("%08X", Integer.reverseBytes(area.getObjectId())));
        Assert.assertEquals(blankTick(gms), blankTick(PacketBytes.hex(sent.get(0)).replace(" ", "")));
    }

    @Test
    public void theTalismanLastsItsTimeAndItsAttackDelay() {
        Assert.assertEquals(LASTS_MS, area.getKind().lastsMs());
    }
}
