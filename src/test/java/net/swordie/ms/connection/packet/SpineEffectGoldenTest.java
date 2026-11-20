package net.swordie.ms.connection.packet;

import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.world.field.MapTaggedObject;
import net.swordie.ms.world.field.SpineEffect;
import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

public class SpineEffectGoldenTest {

    @Test
    public void backAlphaShown() {
        assertBytes("89000B006C69676874537072696E6701000000FF00000000000000",
                FieldPacket.setSpineBackEffect(SpineEffect.alpha("lightSpring", 255, 0)));
    }

    @Test
    public void objectAlphaHidden() {
        assertBytes("8A000900706F6C6C7574696F6E010000000000000000000000",
                FieldPacket.setSpineObjectEffect(SpineEffect.alpha("pollution", 0, 0)));
    }

    @Test
    public void odiumTagHidden() {
        assertBytes("8100 01 0300 6F6666 00 00000000 00000000",
                MapLoadable.setMapTaggedObjectSmoothVisible(new MapTaggedObject("off", false, 0, 0)));
    }

    @Test
    public void odiumTagStateHidden() {
        assertBytes("A603 01000000 0300 6F6666 00 00 00000000", MapLoadable.tagState("off", false, 0));
    }

    @Test
    public void tagStateShown() {
        assertBytes("A603 01000000 0B00 6C69676874537072696E67 01 00 00000000",
                MapLoadable.tagState("lightSpring", true, 0));
    }
}
