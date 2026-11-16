package net.swordie.ms.handlers.user;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.mockutil.MockUtil;
import net.swordie.ms.mockutil.StandInDatabase;
import org.junit.Rule;
import org.junit.Test;

import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;

/** The key window's requests by their first byte: the pet potions here, an unknown type only logged. */
public class FuncKeyRequestTest {
    @Rule
    public StandInDatabase db = new StandInDatabase();

    private static final int POTION = 2000005;

    private static byte[] request(int type, int item) {
        return new byte[]{(byte) type, (byte) item, (byte) (item >> 8), (byte) (item >> 16), (byte) (item >> 24)};
    }

    private static Char character() {
        Char chr = spy(MockUtil.createChar());
        chr.setQuestManager(new QuestManager(chr));
        return chr;
    }

    @Test
    public void thePetPotionsAreSet() {
        Char chr = character();
        UserHandler.handleFuncKeyMappedModified(chr, new InPacket(request(1, POTION)));
        verify(chr).setPetHpPotion(POTION);
        UserHandler.handleFuncKeyMappedModified(chr, new InPacket(request(2, POTION)));
        verify(chr).setPetMpPotion(POTION);
        UserHandler.handleFuncKeyMappedModified(chr, new InPacket(request(6, POTION)));
        verify(chr).setPetAcPotion(POTION);
    }

    @Test
    public void anUnknownTypeChangesNothing() {
        Char chr = character();
        UserHandler.handleFuncKeyMappedModified(chr, new InPacket(request(4, POTION)));
        verify(chr, never()).setPetHpPotion(POTION);
        verify(chr, never()).setPetAcPotion(POTION);
    }
}
