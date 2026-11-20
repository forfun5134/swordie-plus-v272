package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.guild.result.GuildResult;
import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/** The records of a new character's login, byte for byte as GMS sent them (build 272, Channel 1 at 22:29:34). */
public class LoginPacketsGoldenTest {

    @Test
    public void loginRecordsMatchGms() {
        assertBytes("2400000000000000", LoginPackets.authMessage());
        assertBytes("4203", LoginPackets.questClear());
        assertBytes("8602000000000000", LoginPackets.skillSequenceBuffs());
        assertBytes("C0000000", LoginPackets.claimServerAvailableTime());
        assertBytes("C10000", LoginPackets.claimServerStatus());
        assertBytes("7201110000000000000000000000000000", LoginPackets.mentoring());
        assertBytes("810300", LoginPackets.fieldFlag(false));
        assertBytes("A4030000000000", LoginPackets.fieldTagVisibleInit());
        assertBytes("EC0500", LoginPackets.userLocalIntListOff());
        assertBytes("080600", LoginPackets.monsterDebuffMarkOff());
        assertBytes("F60500", LoginPackets.userLocalIntListsOff());
        assertBytes("7F03000000000000000000000000000000000000000000000000000000000000F03F00000000", LoginPackets.annualEventNone());
        assertBytes("FD0000", LoginPackets.potionDiscountRate(0));
        assertBytes("630500", LoginPackets.isUniverse(false));
        assertBytes("0D01", LoginPackets.buyEquipExt());
    }

    @Test
    public void noTownPortalMatchesGms() {
        assertBytes("E600FFC99A3BFFC99A3B", WvsContext.townPortal(null));
    }

    @Test
    public void channelEntryRecordsMatchGms() {
        assertBytes("85010000FF0000FF0000FF0000FF0000FF", WvsContext.updateEventNameTag(new int[]{}));
        assertBytes("2C02FAA407000000000000", LoginPackets.loginEventObjectOff());
        assertBytes("2F04AE12C7000000000000000000", LoginPackets.userCommonIdPair(0x00C712AE));
        assertBytes("E5009E000000" + "00000000", WvsContext.guildResult(GuildResult.battleSkillOpen((net.swordie.ms.client.guild.Guild) null)));
        assertBytes("E50083000000" + "0000", WvsContext.guildResult(GuildResult.contentToken("")));
        assertBytes("A400" + "000001" + "0000000000000000" + "010100", WvsContext.statChangePoint(new Char(), (byte) 1));
    }
}
