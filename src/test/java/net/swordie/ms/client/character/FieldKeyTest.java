package net.swordie.ms.client.character;

import org.junit.Assert;
import org.junit.Test;
import org.mockito.Mockito;

import static org.mockito.Mockito.mock;

/**
 * The SET_FIELD key the client echoes in its field requests: 1 on the login SET_FIELD, then one more on every field
 * change, as on GMS (271 Akechi Normal.txt: 2, 3, 4, 5 on the warps after login), and never 1 again until the next login.
 */
public class FieldKeyTest {

    private static Char newChar() {
        return mock(Char.class, Mockito.CALLS_REAL_METHODS);
    }

    @Test
    public void loginIsOneAndEveryWarpAddsOne() {
        Char chr = newChar();
        Assert.assertEquals(1, chr.nextFieldKey(true));
        Assert.assertEquals(2, chr.nextFieldKey(false));
        Assert.assertEquals(3, chr.nextFieldKey(false));
        Assert.assertEquals(1, chr.nextFieldKey(true));
        Assert.assertEquals(2, chr.nextFieldKey(false));
    }

    @Test
    public void pastTheByteItGoesBackToTwo() {
        Char chr = newChar();
        chr.nextFieldKey(true);
        int key = 1;
        for (int i = 0; i < 254; i++) {
            key = chr.nextFieldKey(false);
        }
        Assert.assertEquals(255, key);
        Assert.assertEquals(2, chr.nextFieldKey(false));
    }

    @Test
    public void aWarpBeforeAnyLoginIsNotTheLoginKey() {
        Assert.assertEquals(2, newChar().nextFieldKey(false));
    }
}
