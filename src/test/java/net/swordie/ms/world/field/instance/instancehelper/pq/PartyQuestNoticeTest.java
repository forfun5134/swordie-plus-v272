package net.swordie.ms.world.field.instance.instancehelper.pq;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.enums.ChatType;
import net.swordie.ms.world.field.Field;
import org.junit.Test;
import org.mockito.Mockito;

/** A party quest's notice reaches every character on the map, and a map that isn't there is skipped. */
public class PartyQuestNoticeTest {

    @Test
    public void everyoneOnTheMapGetsTheNotice() {
        Field field = new Field(925100000);
        Char first = Mockito.mock(Char.class);
        Char second = Mockito.mock(Char.class);
        field.getChars().add(first);
        field.getChars().add(second);
        PartyQuestInstanceHelper.notice(field, "Stage clear! Head through the portal.");
        Mockito.verify(first).chatMessage(ChatType.SystemNotice, "Stage clear! Head through the portal.");
        Mockito.verify(second).chatMessage(ChatType.SystemNotice, "Stage clear! Head through the portal.");
    }

    @Test
    public void noMapNoNotice() {
        PartyQuestInstanceHelper.notice(null, "Stage clear! Head through the portal.");
    }
}
