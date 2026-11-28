package net.swordie.ms.client.friend;

import net.swordie.ms.client.User;
import net.swordie.ms.client.character.Char;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class FriendShownNameTest {

    private static Friend friend(FriendFlag flag, Char chr) {
        Friend f = new Friend();
        f.setName("Added");
        f.setFlag(flag);
        f.setChr(chr);
        return f;
    }

    private static Char playing(String name) {
        Char chr = mock(Char.class);
        when(chr.getName()).thenReturn(name);
        when(chr.getUser()).thenReturn(mock(User.class));
        return chr;
    }

    @Test
    public void onlineAccountFriendShowsTheCharacterBeingPlayed() {
        assertEquals("Playing", friend(FriendFlag.AccountFriendOnline, playing("Playing")).shownName());
    }

    @Test
    public void offlineOrCharacterFriendsKeepTheirName() {
        assertEquals("Added", friend(FriendFlag.AccountFriendOffline, null).shownName());
        assertEquals("Added", friend(FriendFlag.FriendOnline, playing("Playing")).shownName());
        assertEquals("Added", friend(FriendFlag.AccountFriendRequest, playing("Playing")).shownName());
    }
}
