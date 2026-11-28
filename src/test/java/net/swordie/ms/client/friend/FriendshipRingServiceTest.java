package net.swordie.ms.client.friend;

import net.swordie.ms.connection.OutPacket;
import org.junit.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/** The ring pairs sn00py contributed: which rings pair up, each side's view, and the login lists the client reads. */
public class FriendshipRingServiceTest {

    private static final int CLOVER_RING = 1112800;
    private static final int COUPLE_RING = 1112001;
    private static final int WEDDING_RING = 1112803;
    private static final int ALICE = 10;
    private static final int BOB = 20;
    private static final int CAROL = 30;

    private static FriendshipPair pair(long id, int a, String nameA, long ringA, int b, String nameB, long ringB) {
        return new FriendshipPair(id, FriendshipPair.Kind.FRIENDSHIP, 0, CLOVER_RING, a, nameA, ringA, b, nameB, ringB,
                0);
    }

    @Test
    public void ringKinds() {
        assertEquals(FriendshipPair.Kind.FRIENDSHIP, FriendshipPair.Kind.ofRing(CLOVER_RING));
        assertEquals(FriendshipPair.Kind.COUPLE, FriendshipPair.Kind.ofRing(COUPLE_RING));
        // the wedding ring is in the friendship range, but the Cash Shop doesn't sell it (it isn't a cash item)
        assertEquals(FriendshipPair.Kind.FRIENDSHIP, FriendshipPair.Kind.ofRing(WEDDING_RING));
        assertNull(FriendshipPair.Kind.ofRing(1112400));
        for (FriendshipPair.Kind kind : FriendshipPair.Kind.values()) {
            assertEquals(kind, FriendshipPair.Kind.getByValue(kind.getValue()));
        }
        assertNull(FriendshipPair.Kind.getByValue(0));
    }

    @Test
    public void eachSideSeesTheOther() {
        FriendshipPair p = pair(1, ALICE, "Alice", 100, BOB, "Bob", 200);
        FriendshipPair.Side alice = p.side(ALICE);
        assertEquals(100, alice.ownRing());
        assertEquals(BOB, alice.partnerId());
        assertEquals("Bob", alice.partnerName());
        assertEquals(200, alice.partnerRing());
        FriendshipPair.Side bob = p.side(BOB);
        assertEquals(200, bob.ownRing());
        assertEquals("Alice", bob.partnerName());
        assertNull(p.side(CAROL));
    }

    @Test
    public void unlinkingRemembersWho() {
        FriendshipPair p = pair(1, ALICE, "Alice", 100, BOB, "Bob", 200);
        assertTrue(p.isLinked());
        FriendshipPair unlinked = p.unlinkedBy(ALICE);
        assertFalse(unlinked.isLinked());
        assertEquals(ALICE, unlinked.unlinkedBy());
        assertEquals(p.id(), unlinked.id());
    }

    @Test
    public void indexListsEveryPairUnderBothCharacters() {
        FriendshipPair ab = pair(1, ALICE, "Alice", 100, BOB, "Bob", 200);
        FriendshipPair ac = pair(2, ALICE, "Alice", 101, CAROL, "Carol", 300);
        Map<Integer, List<FriendshipPair>> index = FriendshipRingService.index(List.of(ab, ac));
        assertEquals(List.of(ab, ac), index.get(ALICE));
        assertEquals(List.of(ab), index.get(BOB));
        assertEquals(List.of(ac), index.get(CAROL));
    }

    @Test
    public void friendshipListIs37BytesAPair() {
        FriendshipPair ab = pair(1, ALICE, "Alice", 100, BOB, "Bob", 200);
        OutPacket out = new OutPacket();
        FriendshipRingService.encodeList(List.of(ab), ALICE, true, out);
        ByteBuffer in = ByteBuffer.wrap(out.getData()).order(ByteOrder.LITTLE_ENDIAN);
        assertEquals(2 + 37, in.remaining());
        assertEquals(1, in.getShort());
        assertEquals(BOB, in.getInt());
        byte[] name = new byte[13];
        in.get(name);
        assertEquals("Bob", new String(name, StandardCharsets.US_ASCII).trim().replace("\0", ""));
        assertEquals(100, in.getLong());
        assertEquals(200, in.getLong());
        assertEquals(CLOVER_RING, in.getInt());
    }

    @Test
    public void coupleListIs33BytesAPair() {
        FriendshipPair ab = pair(1, ALICE, "Alice", 100, BOB, "Bob", 200);
        OutPacket out = new OutPacket();
        FriendshipRingService.encodeList(List.of(ab), BOB, false, out);
        assertEquals(2 + 33, out.getLength());
        OutPacket empty = new OutPacket();
        FriendshipRingService.encodeList(List.of(), BOB, false, empty);
        assertEquals(2, empty.getLength());
    }
}
