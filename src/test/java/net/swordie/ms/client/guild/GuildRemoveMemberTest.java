package net.swordie.ms.client.guild;

import net.swordie.ms.client.character.Char;
import org.junit.Assert;
import org.junit.Test;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class GuildRemoveMemberTest {

    private static Char chr(int id) {
        Char chr = mock(Char.class);
        when(chr.getId()).thenReturn(id);
        return chr;
    }

    @Test
    public void aLeaverWhoseEntryHoldsNoCharIsRemoved() {
        Guild guild = new Guild(true);
        GuildMember left = new GuildMember(guild);
        left.setCharID(69);
        guild.getMembers().add(left);

        guild.removeMember(chr(69));

        Assert.assertNull(guild.getMemberByCharID(69));
    }

    @Test
    public void aLeaverWithNoEntryChangesNothing() {
        Guild guild = new Guild(true);
        GuildMember other = new GuildMember(guild);
        other.setCharID(288);
        guild.getMembers().add(other);

        guild.removeMember(chr(69));

        Assert.assertEquals(1, guild.getMembers().size());
    }

    @Test
    public void theMemberIsFoundByItsCharacterId() {
        Guild guild = new Guild(true);
        GuildMember gm = new GuildMember(guild);
        gm.setCharID(69);
        guild.getMembers().add(gm);

        Assert.assertSame(gm, guild.getMemberByChar(chr(69)));
        Assert.assertNull(guild.getMemberByChar(null));
    }
}
