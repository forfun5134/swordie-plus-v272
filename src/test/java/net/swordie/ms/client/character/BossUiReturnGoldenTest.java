package net.swordie.ms.client.character;

import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.loaders.containerclasses.FieldInfo;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.util.ResetClock;
import net.swordie.ms.world.field.Field;
import org.junit.After;
import org.junit.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Move to Boss and the way back as GMS v272: Nameless Town to Magnus through the boss window, then Magnus's entrance
 * portal back (gms-1111-v272-1111-night 2356 Channel 1 24:26:52.610-.705 and 24:28:18.850-.944).
 */
public class BossUiReturnGoldenTest {

    private static final int NAMELESS_TOWN = 450001000;
    private static final int MAGNUS_ENTRANCE = 401060000;
    private static final int MESSAGE = 0x00B5;
    private static final int HENESYS = 100000000;

    private final List<String> messages = new ArrayList<>();
    private final List<Integer> warps = new ArrayList<>();
    private int field = NAMELESS_TOWN;
    private boolean town;

    @After
    public void clock() {
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE, Clock.systemUTC());
    }

    private Char character() {
        Char chr = new Char() {
            @Override
            public int getFieldID() {
                return field;
            }

            @Override
            public void write(OutPacket outPacket) {
                if (outPacket.getHeader() == MESSAGE) {
                    byte[] data = outPacket.getData();
                    messages.add(HexFormat.ofDelimiter(" ").withUpperCase().formatHex(data, 2, data.length));
                }
            }

            @Override
            public Field getField() {
                FieldInfo info = new FieldInfo(field);
                info.setTown(town);
                Field f = mock(Field.class);
                when(f.getInfo()).thenReturn(info);
                return f;
            }

            @Override
            public void warp(int fieldId) {
                warps.add(fieldId);
            }
        };
        chr.setId(1);
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.setQuestManager(new QuestManager(chr));
        return chr;
    }

    @Test
    public void moveToBossRemembersTheMapAndTheWayOutLeadsBack() {
        GameDataAssume.wz();
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE,
                Clock.fixed(Instant.parse("2026-11-12T08:26:52Z"), ZoneOffset.UTC));
        Char chr = character();
        BossUiEntry.rememberOrigin(chr);
        assertEquals(List.of("0D 61 1C 00 00 00 00",
                "0D 61 1C 00 00 0E 00 6D 61 70 52 3D 34 35 30 30 30 31 30 30 30",
                "0D 61 1C 00 00 22 00 6D 61 70 52 3D 34 35 30 30 30 31 30 30 30 3B 74 69 6D 65 3D 32 36 2F 31 31 2F 31"
                        + " 32 2F 30 38 2F 32 36"), messages);
        assertEquals(NAMELESS_TOWN, BossUiEntry.origin(chr));

        field = MAGNUS_ENTRANCE;
        messages.clear();
        assertTrue(BossUiEntry.isExit(MAGNUS_ENTRANCE, "BPReturn_Magnus2"));
        assertFalse(BossUiEntry.isExit(MAGNUS_ENTRANCE, "enter_magnusDoor"));
        assertTrue(BossUiEntry.leave(chr));
        assertEquals(List.of("0B 5B 00 59 6F 75 20 65 6E 74 65 72 65 64 20 76 69 61 20 74 68 65 20 42 6F 73 73 20 55 49"
                        + " 2F 4D 61 70 6C 65 20 50 6C 61 6E 6E 65 72 2C 20 73 6F 20 79 6F 75 27 6C 6C 20 62 65 20 72 65"
                        + " 74 75 72 6E 65 64 20 74 6F 20 79 6F 75 72 20 70 72 65 76 69 6F 75 73 20 6C 6F 63 61 74 69 6F"
                        + " 6E 2E",
                "0D 61 1C 00 00 13 00 74 69 6D 65 3D 32 36 2F 31 31 2F 31 32 2F 30 38 2F 32 36"), messages);
        assertEquals(List.of(NAMELESS_TOWN), warps);
        assertEquals(0, BossUiEntry.origin(chr));
        assertFalse(BossUiEntry.leave(chr));
    }

    @Test
    public void aTownReachedAnotherWayForgetsTheWayBack() {
        GameDataAssume.wz();
        Char chr = character();
        BossUiEntry.rememberOrigin(chr);

        field = MAGNUS_ENTRANCE;
        BossUiEntry.onFieldEnter(chr);
        assertEquals(NAMELESS_TOWN, BossUiEntry.origin(chr));

        field = HENESYS;
        town = true;
        BossUiEntry.onFieldEnter(chr);
        assertEquals(0, BossUiEntry.origin(chr));
        assertFalse(BossUiEntry.leave(chr));
    }
}
