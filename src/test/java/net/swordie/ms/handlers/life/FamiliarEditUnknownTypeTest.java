package net.swordie.ms.handlers.life;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.familiar.FamiliarModifiedType;
import net.swordie.ms.connection.InPacket;
import org.junit.Test;
import org.mockito.Mockito;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

/**
 * FAMILIAR_EDIT_REQUEST types the client never sends (result-only 7, 10, 11, or a number with no type) are released
 * quietly, as GMS answers nothing to them: no chat line, the client's request lock is cleared.
 */
public class FamiliarEditUnknownTypeTest {

    private static Char send(int... body) {
        byte[] bytes = new byte[body.length];
        for (int i = 0; i < body.length; i++) {
            bytes[i] = (byte) body[i];
        }
        Char chr = Mockito.mock(Char.class);
        FamiliarHandler.handleFamiliarEditRequest(chr, new InPacket(bytes));
        return chr;
    }

    private static void assertQuiet(Char chr) {
        verify(chr, never()).chatMessage(anyString());
        verify(chr, never()).chatMessage(anyString(), any(Object[].class));
        verify(chr).dispose();
        verify(chr, never()).write(any());
    }

    @Test
    public void resultOnlyTypesAreReleasedQuietly() {
        for (FamiliarModifiedType type : new FamiliarModifiedType[]{FamiliarModifiedType.RankIncreased,
                FamiliarModifiedType.MaxLvIncreased, FamiliarModifiedType.FamiliarSlotExpanded}) {
            assertQuiet(send(type.getVal(), 0x1C, 0, 0, 0));
        }
    }

    @Test
    public void aTypeWithNoNameIsReleasedQuietly() {
        assertQuiet(send(0x63, 0, 0, 0, 0));
        assertQuiet(send(6));
    }

    @Test
    public void everyTypeTheClientSendsIsARequest() {
        for (int t : new int[]{0, 1, 2, 3, 4, 5, 12, 13, 14, 15}) {
            assertTrue("type " + t, FamiliarModifiedType.byVal((byte) t).isRequest());
        }
        assertFalse(FamiliarModifiedType.RankIncreased.isRequest());
    }
}
