package net.swordie.ms.client.alliance;

import net.swordie.ms.client.guild.Guild;
import net.swordie.ms.client.guild.GuildMember;
import net.swordie.ms.connection.packet.AlliancePacket;
import net.swordie.ms.handlers.header.InHeader;
import net.swordie.ms.handlers.header.OutHeader;
import org.junit.Test;

import static net.swordie.ms.ServerConstants.UNVERIFIED_OP;
import static org.junit.Assert.assertEquals;

/**
 * The v272 client has no alliance opcodes of its own: the alliance window sends GUILD_REQUEST types and reads
 * alliance events as GUILD_RESULT types, so the old ALLIANCE_* opcodes stay unused.
 */
public class AllianceOpcodesV272Test {

    @Test
    public void oldAllianceOpcodesStayUnused() {
        assertEquals(UNVERIFIED_OP, InHeader.ALLIANCE_REQUEST.getValue());
        assertEquals(UNVERIFIED_OP, InHeader.ALLIANCE_RESULT.getValue());
        assertEquals(UNVERIFIED_OP, OutHeader.ALLIANCE_RESULT.getValue());
    }

    @Test
    public void noAllianceSlotBetweenGuildResultAndTownPortal() {
        // 271.5 had ALLIANCE_RESULT between these two; the v272 client reads TOWN_PORTAL right after GUILD_RESULT
        assertEquals(229, OutHeader.GUILD_RESULT.getValue());
        assertEquals(OutHeader.GUILD_RESULT.getValue() + 1, OutHeader.TOWN_PORTAL.getValue());
    }

    @Test
    public void allianceRankChangeGoesOutAsGuildResult() {
        Alliance alliance = new Alliance(true);
        alliance.setId(7);
        Guild guild = new Guild(true);
        guild.setId(0x86);
        GuildMember member = new GuildMember(guild);
        member.setCharID(0x3B42);
        member.setAllianceGrade(3);
        assertEquals(OutHeader.GUILD_RESULT.getValue(), AlliancePacket.setGrade(alliance, guild, member).getHeader());
    }
}
