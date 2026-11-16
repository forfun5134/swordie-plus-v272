package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.avatar.AvatarLook;
import net.swordie.ms.client.character.avatar.EarStyle;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.world.World;
import net.swordie.ms.mockutil.StandInDatabase;
import org.junit.Rule;
import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.zip.GZIPInputStream;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

public class V272LoginChainTest {

    @Rule public StandInDatabase database = new StandInDatabase();

    private static final int HEADER = 2;
    private static final byte[] SEND_IV = {(byte) 0xAD, 0x66, 0x5B, 0x1A};
    private static final byte[] RECV_IV = {(byte) 0xD8, 0x55, (byte) 0x81, 0x70};
    private static final String LOGIN_HELLO = "3200100103003"
            + "23A30AD665B1AD855817008000110010300323A30AD665B1AD855817008426A0000426A000000000000010005" + "00";
    private static final byte[] CHANNEL_SEND_IV = {(byte) 0xBC, 0x15, (byte) 0xE5, 0x00};
    private static final byte[] CHANNEL_RECV_IV = {(byte) 0x99, 0x11, 0x41, 0x02};
    private static final String CHANNEL_HELLO_BEFORE_ITS_TYPE = "0F00100101003" + "2BC15E5009911410208";
    private static final int GMS_JOB_VALUES_LENGTH = 119;
    private static final int JOB_SLOTS = 39;
    private static final int LETHE_SLOT = 32;
    private static final int FIRST_HIGH_RACE_SLOT = 33;
    private static final String GMS_WORLD_HEAD = "010400" + "42657261" + "00".repeat(21) + "FFFFFFFF";
    private static final String GMS_LOOK = "H4sIAAAAAAAC/2NkAIFnsQwM73iADOZFDAyM7V78DGwLDAQY2FujBRi4ffzFGAwf5QoymCs8EmT4//8/"
            + "SAdIEBMwwgHDKBgFBMD/elTsX5SSWhSSWlxCHfMBnD7+y9sCAAA=";

    @Test
    public void theLoginHelloIsTheOneGmsSends() {
        assertEquals(LOGIN_HELLO, hex(Login.sendConnect(SEND_IV, RECV_IV, false).getData()));
    }

    @Test
    public void theChannelHelloIsTheOneGmsSends() {
        String hello = hex(Login.sendConnect(CHANNEL_SEND_IV, CHANNEL_RECV_IV, true).getData());
        assertEquals(CHANNEL_HELLO_BEFORE_ITS_TYPE, hello.substring(0, hello.length() - 2));
    }

    @Test
    public void theJobListHas39Slots() {
        byte[] data = Login.sendJobValues().getData();
        assertEquals(GMS_JOB_VALUES_LENGTH, data.length - HEADER);
        assertEquals("slots after the two head bytes", JOB_SLOTS, (data.length - HEADER - 2) / 3);
        assertEquals("the new race's slot is on", 1, data[HEADER + 2 + LETHE_SLOT * 3]);
        assertEquals("race 1000 follows it", 1, data[HEADER + 2 + FIRST_HIGH_RACE_SLOT * 3]);
    }

    @Test
    public void aWorldStartsAsOnGms() {
        World bera = new World(WorldId.Bera, "Bera", 1, "");
        byte[] data = Login.sendWorldInformation(bera, 0, null).getData();
        byte[] head = Arrays.copyOfRange(data, HEADER, HEADER + GMS_WORLD_HEAD.length() / 2);
        assertEquals(GMS_WORLD_HEAD, hex(head));
    }

    @Test
    public void aLookIsTheOneGmsSends() throws IOException {
        AvatarLook look = new AvatarLook(true);
        look.setGender(1);
        look.setSkin(0);
        look.setFace(24038);
        look.setJob(3310);
        look.setHair(41475);
        look.setHairEquips(List.of(1002119, 1061024, 1072005, 1462092, 1142242, 1172000));
        look.setUnseenEquips(List.of());
        look.setTotems(List.of());
        look.setPetIDs(List.of());
        look.setWeaponId(1462092);
        look.setEarStyle(EarStyle.values()[0]);
        look.setName("OrderTest");
        OutPacket out = new OutPacket();
        look.encode(out);
        assertArrayEquals(gunzip(GMS_LOOK), out.getData());
    }

    private static String hex(byte[] data) {
        StringBuilder sb = new StringBuilder();
        for (byte b : data) {
            sb.append(String.format("%02X", b));
        }
        return sb.toString();
    }

    private static byte[] gunzip(String base64) throws IOException {
        try (GZIPInputStream in = new GZIPInputStream(new ByteArrayInputStream(Base64.getDecoder().decode(base64)))) {
            return in.readAllBytes();
        }
    }
}
