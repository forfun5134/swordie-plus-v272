package net.swordie.ms.connection.packet;

import net.swordie.ms.client.jobs.adventurer.archer.BowMaster;
import net.swordie.ms.util.Position;
import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/** A Silhouette Mirage double's attack shows with the SkillSpecial effect at the character (BowMaster.txt 14:46:51.975). */
public class BowMasterSilhouetteMirageGoldenTest {

    private static final Position CHR_POS = new Position(630, -110);

    @Test
    public void doubleAttackEffectMatchesGms() {
        assertBytes("EF04" + "0A" + "4DFDD717" + "00000000" + "76020000" + "92FFFFFF" + "FFFFFFFF",
                UserPacket.effect(Effect.showSillhouteMirageAttack(BowMaster.SILHOUETTE_MIRAGE, 0, CHR_POS)));
    }
}
