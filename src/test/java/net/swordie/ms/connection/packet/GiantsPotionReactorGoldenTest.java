package net.swordie.ms.connection.packet;

import net.swordie.ms.life.Reactor;
import net.swordie.ms.util.Position;
import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/** The Giants' Potion the Rune of Giants leaves behind: its entry and its three state changes. */
public class GiantsPotionReactorGoldenTest {

    private static final int POTION = 9999020;
    private static final int OBJECT_ID = 0x0D9A44AA;
    private static final int DRINKER = 1000004;

    private static Reactor potion(int state, int owner) {
        Reactor reactor = new Reactor(POTION);
        reactor.setObjectId(OBJECT_ID);
        reactor.setPosition(new Position(-315, -81));
        reactor.setName("earthQuakeReactor");
        reactor.setState((byte) state);
        reactor.setOwnerID(owner);
        return reactor;
    }

    @Test
    public void enters() {
        assertBytes("9A07 00 AA449A0D AC929800 00 C5FEAFFF 00 1100 6561727468517561 6B65526561 63746F72",
                ReactorPool.reactorEnterField(potion(0, 0)));
    }

    @Test
    public void tremors() {
        assertBytes("8E07 AA449A0D 01 C5FEAFFF 0000 00 B0040000 00000000",
                ReactorPool.reactorChangeState(potion(1, 0), (short) 0, 1200));
    }

    @Test
    public void isDrunk() {
        assertBytes("8E07 AA449A0D 02 C5FEAFFF 0000 00 C0030000 44420F00",
                ReactorPool.reactorChangeState(potion(2, DRINKER), (short) 0, 960));
    }

    @Test
    public void fades() {
        assertBytes("8E07 AA449A0D 03 C5FEAFFF 0000 00 00000000 44420F00",
                ReactorPool.reactorChangeState(potion(3, DRINKER), (short) 0, 0));
    }
}
