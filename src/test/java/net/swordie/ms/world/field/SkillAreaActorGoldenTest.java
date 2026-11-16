package net.swordie.ms.world.field;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.ActorPacket;
import net.swordie.ms.connection.packet.PacketBytes;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.util.Position;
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

/** Lynn's burning fissure as GMS sends it on the field's actor channel (Lynn All Skills 1-5.txt, object 0xEC). */
public class SkillAreaActorGoldenTest {

    private static final int GMS_LYNN = 0x0096D9B6;
    private static final int GMS_USER = 0x04C064A0;
    private static final int FISSURE = 172111002;
    private static final int FISSURE_LEVEL = 15;
    private static final int GMS_TARGETS = 7;
    private static final float GMS_LIFE_SEC = 30600 * 0.001f;
    private static final int GMS_HITS = 30;
    private static final long FISSURE_ASSET = 0xb0af0515d43ec251L;
    private static final int GMS_FIELD_TICK = 0x0001462B;
    private static final String HEADER = "B703";
    private static final String GMS_OBJECT = "EC000000";
    private static final String GMS_CREATE = "0BEC00000099D12D35030001000000000000000000020000000000000000000300000000000000000004000000000000"
            + "0000000500000000000000803F06000000070000000000000000000800000018450060A8C4090000000000000000000A"
            + "00000000000B00000000000C002B4601000D00000000000E00000F00001000A064C004B6D99600110001120001130000"
            + "14009A34420A15000F00000016000700000017000000803F1800000000001900CECCF4411A00001B0000000000000000"
            + "001C00011D00001E001E0000001F0051C23ED41505AFB00000000000";
    private static final String GMS_ENDING = "0BEC00000099D12D3503001D00010000000000";

    private Field field;
    private Char lynn;
    private final List<OutPacket> sent = new ArrayList<>();
    private SkillAreaActor area;

    @Before
    public void lynnInAMap() {
        field = new Field(0);
        lynn = spy(new Char());
        Client client = mock(Client.class);
        doAnswer(i -> sent.add(i.getArgument(0))).when(client).write(any(OutPacket.class));
        doReturn(client).when(lynn).getClient();
        doReturn(GMS_LYNN).when(lynn).getId();
        doReturn(GMS_USER).when(lynn).getUserId();
        doReturn(field).when(lynn).getField();
        field.getChars().add(lynn);
        SkillAreaActor.Kind kind = new SkillAreaActor.Kind(FISSURE, GMS_TARGETS, 1f, GMS_LIFE_SEC, GMS_HITS,
                FISSURE_ASSET);
        area = SkillAreaActor.spawn(lynn, kind, FISSURE_LEVEL, new Position(2432, -1347), 0);
    }

    @After
    public void destroy() {
        area.end();
    }

    private String ours(String gms) {
        return gms.replace(GMS_OBJECT, String.format("%08X", Integer.reverseBytes(area.getObjectId())));
    }

    @Test
    public void createCarriesTheSkillOwnerPlaceAndTime() {
        Assert.assertEquals(1, sent.size());
        Assert.assertEquals(OutHeader.FIELD_ACTOR_REPLICATION.getValue(), sent.get(0).getHeader());
        OutPacket create = ActorPacket.fieldStream(area.encodeCreate(GMS_FIELD_TICK));
        PacketBytes.assertBytes(HEADER + ours(GMS_CREATE), create);
    }

    @Test
    public void endingSendsTheEndFlagOnce() {
        area.end();
        area.end();
        Assert.assertEquals(2, sent.size());
        PacketBytes.assertBytes(HEADER + ours(GMS_ENDING), sent.get(1));
        Assert.assertTrue(area.isEnding());
    }
}
