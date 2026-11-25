package net.swordie.ms.client.jobs.sengoku;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.SkillStat;
import net.swordie.ms.client.character.skills.UserSkillUseInfo;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.client.character.skills.info.SkillUseInfo;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.PacketBytes;
import net.swordie.ms.connection.packet.UserPacket;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.util.Position;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.SkillAreaActor;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Spirit Chains' barrier as GMS sends it (Full Clear Lucid and Will Easy Mode.txt: attack 42121001 at 16:04:39.979, the
 * client's bind-barrier RPC with the spot (-138, 107) at 16:04:40.424, this create at 16:04:40.471, object 0x1A; the
 * client then attacks from it with 42121026 ten times, and GMS sends the end flag at 16:04:51.239). Level 10. The field
 * time (slot 12) is blanked. Before it, GMS sends the chain back (0x04D6 SkillObjectEffect) with the points the
 * client's attack carried; the client asks for the barrier where the chain lands.
 */
public class KannaSpiritChainsAreaGoldenTest {

    private static final int GMS_KANNA = 0x000FD429;
    private static final int GMS_USER = 0x0BA394A1;
    private static final int LEVEL = 10;
    private static final long LASTS_MS = 10000;
    private static final Position GMS_SPOT = new Position(-138, 107);
    private static final String HEADER = "B803";
    private static final String GMS_OBJECT = "1A000000";
    private static final String GMS_CREATE =
            "0B1A00000099D12D35030001000000000000000000020000000000000000000300000000000000000004000000000000"
            + "0000000500000000000000803F0600000007000000000000000000080000000AC30000D642090000000000000000000A"
            + "00000000000B00000000000C00E45C00000D00000000000E00000F00001000A194A30B29D40F00110001120001130000"
            + "140029B7820215000A00000016000000000017000000803F1800000000001900000020411A00001B0000000000000000"
            + "001C00011D00001E000A0000001F002B6ACDB4254BCE280000000000";
    /** The attack's skill-use block (16:04:39.979): crc, flag, empty list, then 0x48 (36 zigzag) and the chain. */
    private static final String GMS_ATTACK_SKILL_USE = "A58DEED40100000000FFFFFFFF48";
    private static final String GMS_CHAIN = "0000C0C000800FC300006EC3000074C2000018C20000D6420000" + "0AC30000D642B8C12401";
    /** The chain GMS sends after the bind (16:04:40.037, 0x04D6). */
    private static final String GMS_CHAIN_EFFECT = "6B29B78202" + GMS_CHAIN + "0000FA4428000000";
    private static final String SLOT_11 = "0B0000000000";
    private static final int TICK_AT = (HEADER + "0B" + GMS_OBJECT + "99D12D350300").length();

    private final List<OutPacket> sent = new ArrayList<>();
    private Kanna kanna;
    private SkillAreaActor area;

    private static SkillInfo spiritChains() {
        SkillInfo si = new SkillInfo();
        si.setSkillId(Kanna.SPIRIT_CHAINS);
        si.setRootId(Kanna.SPIRIT_CHAINS / 10000);
        si.setMaxLevel(LEVEL);
        si.getSkillStatInfo().put(SkillStat.time, "10");
        si.getSkillStatInfo().put(SkillStat.subTime, "1000");
        si.getSkillStatInfo().put(SkillStat.x, "2000");
        return si;
    }

    @Before
    public void kannaInTheMap() {
        Field field = new Field(0);
        Char chr = mock(Char.class);
        kanna = new Kanna(chr);
        when(chr.getClient()).thenReturn(mock(Client.class));
        when(chr.getId()).thenReturn(GMS_KANNA);
        when(chr.getUserId()).thenReturn(GMS_USER);
        when(chr.getField()).thenReturn(field);
        doAnswer(i -> sent.add(i.getArgument(0))).when(chr).write(any(OutPacket.class));
        field.getChars().add(chr);
    }

    @After
    public void destroy() {
        if (area != null) {
            area.end();
        }
    }

    private static String blankTick(String hex) {
        int slot12 = hex.indexOf(SLOT_11 + "0C00", TICK_AT) + SLOT_11.length();
        return hex.substring(0, slot12 + 4) + "XXXXXXXX" + hex.substring(slot12 + 12);
    }

    @Test
    public void theChainLeavesTheBarrierGmsSends() {
        kanna.onSpiritChainsAttack(LEVEL);
        area = kanna.spiritChainsBarrier(GMS_SPOT, spiritChains());
        Assert.assertNotNull(area);
        Assert.assertEquals(1, sent.size());
        Assert.assertEquals(OutHeader.FIELD_ACTOR_REPLICATION.getValue(), sent.get(0).getHeader());
        String gms = (HEADER + GMS_CREATE)
                .replace("0B" + GMS_OBJECT, "0B" + String.format("%08X", Integer.reverseBytes(area.getObjectId())));
        Assert.assertEquals(blankTick(gms), blankTick(PacketBytes.hex(sent.get(0)).replace(" ", "")));
        Assert.assertEquals(LASTS_MS, area.getKind().lastsMs());
    }

    @Test
    public void theAttackCarriesTheChainAndGmsSendsItBack() {
        AttackInfo ai = new AttackInfo();
        ai.slv = LEVEL;
        ai.sui = new SkillUseInfo();
        InPacket in = new InPacket(HexFormat.of().parseHex(GMS_ATTACK_SKILL_USE + GMS_CHAIN + "0000"));
        new UserSkillUseInfo(ai.sui).decode(in);
        Assert.assertEquals(GMS_CHAIN, HexFormat.of().withUpperCase().formatHex(ai.sui.trailer));
        Assert.assertEquals(2, in.getUnreadAmount());
        String effect = PacketBytes.hex(UserPacket.effect(Kanna.spiritChainsEffect(ai, spiritChains()))).replace(" ", "");
        Assert.assertEquals(GMS_CHAIN_EFFECT, effect.substring(HEADER.length()));
    }

    @Test
    public void noChainEffectWithoutTheAttacksPoints() {
        AttackInfo ai = new AttackInfo();
        ai.slv = LEVEL;
        ai.sui = new SkillUseInfo();
        Assert.assertNull(Kanna.spiritChainsEffect(ai, spiritChains()));
    }

    @Test
    public void oneBarrierPerAttackAndNoneWithoutOne() {
        Assert.assertNull(kanna.spiritChainsBarrier(GMS_SPOT, spiritChains()));
        kanna.onSpiritChainsAttack(LEVEL);
        area = kanna.spiritChainsBarrier(GMS_SPOT, spiritChains());
        Assert.assertNotNull(area);
        Assert.assertNull(kanna.spiritChainsBarrier(GMS_SPOT, spiritChains()));
        Assert.assertEquals(1, sent.size());
    }

    @Test
    public void theServerPlacesTheBarrierWhereTheAttacksChainEnds() {
        AttackInfo ai = new AttackInfo();
        ai.slv = LEVEL;
        ai.sui = new SkillUseInfo();
        new UserSkillUseInfo(ai.sui).decode(new InPacket(HexFormat.of().parseHex(GMS_ATTACK_SKILL_USE + GMS_CHAIN + "0000")));
        Assert.assertEquals(GMS_SPOT, Kanna.spiritChainsLanding(ai, new Position(0, 0)));
    }

    @Test
    public void withoutTheChainTheBarrierGoesOnTheBoundMob() {
        AttackInfo ai = new AttackInfo();
        ai.sui = new SkillUseInfo();
        Assert.assertEquals(new Position(300, -20), Kanna.spiritChainsLanding(ai, new Position(300, -20)));
    }
}
