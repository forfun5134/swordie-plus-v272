package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.AreaDotRect;
import net.swordie.ms.client.jobs.flora.Adele;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.handlers.user.SkillHandler;
import net.swordie.ms.life.AffectedArea;
import net.swordie.ms.util.Position;
import net.swordie.ms.util.Rect;
import org.junit.Test;
import org.mockito.ArgumentCaptor;

import java.util.ArrayList;
import java.util.List;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.junit.Assert.assertEquals;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Shardbreaker's shard rects and shard areas as GMS sends them. */
public class AdeleShardbreakerGoldenTest {

    private static final int SHARDBREAKER = 151121041;
    private static final int CHAR_ID = 1000001;
    private static final Rect SHARD_RECT = new Rect(-175, -385, 175, 30);
    private static final List<Position> SPOTS = List.of(new Position(851, -539), new Position(717, -539),
            new Position(635, -119), new Position(522, -539), new Position(138, -119));

    private static List<AreaDotRect> shardRects() {
        List<AreaDotRect> rects = new ArrayList<>();
        for (int i = 0; i < SPOTS.size(); i++) {
            rects.add(new AreaDotRect(i + 1, SPOTS.get(i).getRectAround(SHARD_RECT)));
        }
        return rects;
    }

    @Test
    public void shardRectsOffered() {
        assertBytes("9D05 91 EC 01 09 00 00 00 00 05 00 00 00"
                        + " 01 00 00 00 A4 02 00 00 64 FC FF FF 02 04 00 00 03 FE FF FF 00"
                        + " 02 00 00 00 1E 02 00 00 64 FC FF FF 7C 03 00 00 03 FE FF FF 00"
                        + " 03 00 00 00 CC 01 00 00 08 FE FF FF 2A 03 00 00 A7 FF FF FF 00"
                        + " 04 00 00 00 5B 01 00 00 64 FC FF FF B9 02 00 00 03 FE FF FF 00"
                        + " 05 00 00 00 DB FF FF FF 08 FE FF FF 39 01 00 00 A7 FF FF FF 00",
                UserLocal.createMultiAreaDotInfo(SHARDBREAKER, shardRects()));
    }

    private static AffectedArea shard(int objectId, int spot, boolean first) {
        Char chr = mock(Char.class);
        when(chr.getId()).thenReturn(CHAR_ID);
        AffectedArea aa = new AffectedArea(SHARDBREAKER);
        aa.setObjectId(objectId);
        aa.setOwner(chr);
        aa.setSkillID(SHARDBREAKER);
        aa.setSlv(1);
        aa.setDelay((short) 3);
        aa.setPosition(SPOTS.get(spot));
        aa.setRect(shardRects().get(spot).rect());
        aa.setDuration(1710);
        aa.setGroupLead(first);
        return aa;
    }

    @Test
    public void firstShardArea() {
        assertBytes("8107 01 00 00 00 00 41 42 0F 00 91 EC 01 09 01 00 03 00"
                        + " A4 02 00 00 64 FC FF FF 02 04 00 00 03 FE FF FF 00 00 00 00 53 03 E5 FD"
                        + " 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00"
                        + " AE 06 00 00 00 00 00 00 00 00 00 00 01 01 00 00 00 00 00",
                FieldPacket.affectedAreaCreated(shard(1, 0, true)));
    }

    @Test
    public void laterShardArea() {
        assertBytes("8107 05 00 00 00 00 41 42 0F 00 91 EC 01 09 01 00 03 00"
                        + " DB FF FF FF 08 FE FF FF 39 01 00 00 A7 FF FF FF 00 00 00 00 8A 00 89 FF"
                        + " 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00"
                        + " AE 06 00 00 00 00 00 00 00 00 00 00 00 01 00 00 00 00 00",
                FieldPacket.affectedAreaCreated(shard(5, 4, false)));
    }

    @Test
    public void clientAnswerGivesTheKeptRects() {
        String reply = "91 EC 01 09 00 00 00 00 05 00 00 00"
                + " 01 00 00 00 01 00 A4 02 00 00 64 FC FF FF 02 04 00 00 03 FE FF FF 00"
                + " 02 00 00 00 01 00 1E 02 00 00 64 FC FF FF 7C 03 00 00 03 FE FF FF 00"
                + " 03 00 00 00 01 00 CC 01 00 00 08 FE FF FF 2A 03 00 00 A7 FF FF FF 00"
                + " 04 00 00 00 01 00 5B 01 00 00 64 FC FF FF B9 02 00 00 03 FE FF FF 00"
                + " 05 00 00 00 01 00 DB FF FF FF 08 FE FF FF 39 01 00 00 A7 FF FF FF 00 FF FF FF FF";
        Char chr = mock(Char.class);
        Adele adele = mock(Adele.class);
        when(chr.getJobHandler()).thenReturn(adele);
        SkillHandler.handleUserCreateMultiAreaDotRequest(chr, new InPacket(bytes(reply)));
        ArgumentCaptor<List<AreaDotRect>> kept = ArgumentCaptor.forClass(List.class);
        verify(adele).createShards(eq(SHARDBREAKER), kept.capture());
        assertEquals(describe(shardRects()), describe(kept.getValue()));
    }

    private static List<String> describe(List<AreaDotRect> rects) {
        List<String> out = new ArrayList<>();
        for (AreaDotRect r : rects) {
            Rect rect = r.rect();
            out.add(r.index() + ":" + rect.getLeft() + "," + rect.getTop() + "," + rect.getRight() + "," + rect.getBottom());
        }
        return out;
    }

    private static byte[] bytes(String hex) {
        String[] parts = hex.trim().split("\\s+");
        byte[] out = new byte[parts.length];
        for (int i = 0; i < parts.length; i++) {
            out[i] = (byte) Integer.parseInt(parts[i], 16);
        }
        return out;
    }

    @Test
    public void shardStaysUpForItsDelayToo() {
        assertEquals(2010, shard(1, 0, true).getLifeMs());
    }
}
