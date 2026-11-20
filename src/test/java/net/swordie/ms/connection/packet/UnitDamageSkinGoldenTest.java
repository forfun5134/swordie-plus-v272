package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.damage.DamageSkinResult;
import net.swordie.ms.client.character.damage.DamageSkinType;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.containerclasses.ItemInfo;
import net.swordie.ms.mockutil.MockUtil;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.util.ResetClock;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/** Applying a unit damage skin item from the damage skin window: the collection, the answer and the skin shown. */
public class UnitDamageSkinGoldenTest {

    private static final int UNIT_SKIN_ITEM = 3130003;

    private static Char withUnitSkin() {
        ItemInfo ii = new ItemInfo();
        ii.setItemId(UNIT_SKIN_ITEM);
        ii.setDamageSkinId(208);
        ItemData.addItemInfo(ii);
        Char chr = MockUtil.createChar();
        chr.setId(1000001);
        chr.setUnitDamageSkin(UNIT_SKIN_ITEM, FileTime.fromEpochMillis(Instant.parse("2026-10-31T19:14:17.214Z").toEpochMilli()));
        return chr;
    }

    @Before
    public void utcClock() {
        ResetClock.useForTest(ZoneOffset.UTC, Clock.systemUTC());
    }

    @After
    public void restoreClock() {
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE, Clock.systemUTC());
    }

    @Test
    public void theCollectionCarriesTheUnitSkinInItsLastRecord() {
        assertBytes("7B02 04 23000000 00000000 00000000 00000000 0040E0FD3B374F01 FFFFFFFF 00000000 0040E0FD3B374F01"
                        + " D0000000 93C22F00 E0712F066C69DD01",
                UserLocal.damageSkinResult(DamageSkinResult.collection(withUnitSkin())));
    }

    @Test
    public void theRequestIsAnsweredWithItsTypeAndOk() {
        assertBytes("7B02 03 00", UserLocal.damageSkinResult(
                DamageSkinResult.answer(DamageSkinType.Req_ActiveUnit, DamageSkinType.Res_Success)));
    }

    @Test
    public void theCharacterShowsTheUnitSkin() {
        assertBytes("2104 41420F00 D0000000 0000 0000", UserPacket.setDamageSkin(withUnitSkin()));
    }
}
