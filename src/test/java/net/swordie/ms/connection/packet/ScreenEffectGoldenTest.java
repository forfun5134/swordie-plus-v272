package net.swordie.ms.connection.packet;

import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.enums.MonsterCollectionResultType;
import net.swordie.ms.world.field.fieldeffect.FieldEffect;
import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/** The letter-box screen effect and the script progress line a Monsterbloom shows. */
public class ScreenEffectGoldenTest {

    @Test
    public void monsterCollectionEffectMatchesGms() {
        assertBytes("2E031728004566666563742F42617369"
                        + "634566662E696D672F6D6F6E73746572"
                        + "436F6C6C656374696F6E476574000000"
                        + "00FFFFFFFF",
                FieldPacket.fieldEffect(FieldEffect.getFieldEffectFromWz("Effect/BasicEff.img/monsterCollectionGet", 0)));
    }

    @Test
    public void progressLineMatchesGms() {
        assertBytes("10013800506F69736F6E20466C6F7765"
                        + "7220686173206265656E206164646564"
                        + "20746F20796F7572204D6F6E73746572"
                        + "20436F6C6C656374696F6E2E",
                UserPacket.scriptProgressMessage("Poison Flower has been added to your Monster Collection."));
    }

    @Test
    public void emptyNewMonsterNoticeMatchesGms() {
        assertBytes("EB010D0000000000000000000000",
                WvsContext.monsterCollectionResult(MonsterCollectionResultType.NewMonsterAdded, null));
    }
}
