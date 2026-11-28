package net.swordie.ms.client.character;

import net.swordie.ms.client.party.Party;
import net.swordie.ms.client.party.PartyMember;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.BossUiPacket;
import net.swordie.ms.constants.FieldConstants;
import net.swordie.ms.enums.BossCooldown;
import net.swordie.ms.handlers.user.UserHandler;
import net.swordie.ms.loaders.FieldData;
import net.swordie.ms.scripts.ScriptManagerImpl;
import net.swordie.ms.world.field.instance.Instance;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

import java.util.Collections;
import java.util.List;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.junit.Assert.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * The boss window's Enter through BossUiEntry.press with the real boss-ui-entries.tsv: the level, party leader, party
 * size and cooldown checks, each refusal answered with BOSS_UI_RESULT 0 so the window takes the next Enter.
 */
public class BossUiEnterChecksTest {

    private static final int LOTUS = 13;
    private static final int NORMAL = 1;
    private static final int EXTREME = 4;
    private static final int DECK = 350060300;
    /** BossParty.img 13: enterFieldID, levelMin */
    private static final int[] LOTUS_WINDOW = {DECK, 190};
    private static final String ANSWERED = "E00000000000";

    private Char chr;
    private ScriptManagerImpl sm;

    @Before
    public void character() {
        chr = Mockito.mock(Char.class);
        sm = Mockito.mock(ScriptManagerImpl.class);
        when(chr.getScriptManager()).thenReturn(sm);
        when(chr.getName()).thenReturn("Tester");
        when(chr.getFieldID()).thenReturn(DECK);
        when(chr.getHP()).thenReturn(1000);
        when(chr.getLevel()).thenReturn((short) 200);
    }

    private Party party(int members, boolean leader) {
        Party party = Mockito.mock(Party.class);
        List<PartyMember> list = Collections.nCopies(members, Mockito.mock(PartyMember.class));
        when(party.getMembers()).thenReturn(list);
        when(chr.getParty()).thenReturn(party);
        when(sm.isPartyLeader()).thenReturn(leader);
        return party;
    }

    private void assertRefused() {
        ArgumentCaptor<OutPacket> written = ArgumentCaptor.forClass(OutPacket.class);
        verify(chr).write(written.capture());
        assertBytes(ANSWERED, written.getValue());
        verify(chr).dispose();
        verify(sm, never()).warpInstanceIn(anyInt(), anyInt(), anyBoolean());
        verify(chr, never()).warp(anyInt());
    }

    @Test
    public void belowTheWindowsLevelIsRefused() {
        when(chr.getLevel()).thenReturn((short) 189);
        BossUiEntry.press(chr, LOTUS, NORMAL, false, LOTUS_WINDOW);
        verify(chr).chatMessage("You need to be level 190 to enter.");
        verify(chr, never()).setBossPractice(anyBoolean());
        verify(sm, never()).checkParty(any(), anyInt());
        assertRefused();
    }

    @Test
    public void aMemberWhoIsNotTheLeaderIsRefused() {
        party(2, false);
        BossUiEntry.press(chr, LOTUS, NORMAL, false, LOTUS_WINDOW);
        verify(chr).chatMessage("Please have your party leader enter the boss.");
        verify(sm, never()).checkParty(any(), anyInt());
        assertRefused();
    }

    @Test
    public void lotusExtremeRefusesAThirdMember() {
        party(3, true);
        BossUiEntry.press(chr, LOTUS, EXTREME, false, LOTUS_WINDOW);
        verify(chr).chatMessage("Only up to 2 party members can enter.");
        verify(sm, never()).checkParty(any(), anyInt());
        assertRefused();
    }

    @Test
    public void lotusExtremeTakesTwoMembersOnToTheCooldownCheck() {
        party(2, true);
        BossUiEntry.press(chr, LOTUS, EXTREME, false, LOTUS_WINDOW);
        verify(sm).checkParty(BossCooldown.LotusExtreme, 190);
        assertRefused();
    }

    @Test
    public void lotusNormalHasNoMemberCap() {
        party(6, true);
        BossUiEntry.press(chr, LOTUS, NORMAL, false, LOTUS_WINDOW);
        verify(sm).checkParty(BossCooldown.Lotus, 190);
        assertRefused();
    }

    @Test
    public void aSoloCharacterOnCooldownIsRefusedAndItsPartyGoes() {
        Party solo = Mockito.mock(Party.class);
        when(solo.getMembers()).thenReturn(List.of(Mockito.mock(PartyMember.class)));
        when(sm.createSoloParty(false)).thenReturn(solo);
        BossUiEntry.press(chr, LOTUS, EXTREME, false, LOTUS_WINDOW);
        verify(sm).checkParty(BossCooldown.LotusExtreme, 190);
        verify(solo).disband(false);
        assertRefused();
    }

    @Test
    public void noEntryOnItsOwnEntranceIsAnsweredToo() {
        when(chr.getFieldID()).thenReturn(970072200);
        BossUiEntry.press(chr, 14, 1, false, new int[]{970072200, 140});
        verify(chr).chatMessage("That boss can't be entered from the boss window yet.");
        assertRefused();
    }

    /**
     * boss, difficulty, entrance map, map entered, clock (s), clock's end map, deaths, cooldown, mode property and its
     * value, and whether GMS v272 shows the waiting room's clocks (boss-ui-entries.tsv room_clocks): rows that
     * follow GMS v272's Enter, or Map.wz's waiting room where GMS shows none.
     */
    private static final Object[][] ENTERS = {
            {3, 2, 262030000, 262031300, 1800, 0, 15, BossCooldown.HillaHard, null, -1, false},
            {10, 1, 401060000, 401060200, 1800, 0, 10, BossCooldown.Magnus, null, -1, false},
            {11, 3, 270050000, 270051100, 1800, 270050000, 5, BossCooldown.PinkBeanHard, null, -1, false},
            {12, 1, 271040000, 271040100, 1800, 271040000, 5, BossCooldown.Cygnus, null, -1, false},
            {21, 1, 221030900, 221030910, 1800, 221030900, 5, BossCooldown.OmniCln, null, -1, false},
            {28, 2, 410000670, 410030100, 600, 410000670, 8, BossCooldown.SerenHard, null, -1, false},
            {31, 0, 410007025, 410030700, 600, 410007025, 0, BossCooldown.Kaling, "kalingMode", 0, true},
            {31, 4, 410007025, 410031000, 600, 410007025, 0, BossCooldown.Kaling, "kalingMode", 3, false},
            {35, 0, 410007019, 410031500, 600, 410007019, 0, BossCooldown.FirstAdversary, "adversaryMode", 0, true},
            {35, 2, 410007019, 410031700, 600, 410007019, 0, BossCooldown.FirstAdversary, "adversaryMode", 2, false},
    };

    @Test
    public void anEnteredRowGoesToItsMapWithItsClockAndDeaths() {
        for (Object[] e : ENTERS) {
            character();
            Party party = party(1, true);
            when(sm.getParty()).thenReturn(party);
            when(party.getPartyMembersInSameField(chr)).thenReturn(Collections.emptySet());
            when(sm.checkParty(any(), anyInt())).thenReturn(true);
            int entrance = (int) e[2];
            when(chr.getFieldID()).thenReturn(entrance);
            BossUiEntry.press(chr, (int) e[0], (int) e[1], false, new int[]{entrance, 100});
            verify(sm).checkParty((BossCooldown) e[7], 100);
            verify(sm).warpInstanceIn((int) e[3], 0, true);
            if ((boolean) e[10] && FieldConstants.isBossWaitingRoom(FieldData.getFieldInfoById((int) e[3]))) {
                verify(sm).setNextInstanceProperty(Instance.ENTRY_CLOCK_KEY, (int) e[4]);
                verify(sm, never()).setInstanceTime(anyInt(), anyInt());
            } else {
                verify(sm).setInstanceTime((int) e[4], (int) e[5]);
            }
            if ((int) e[6] > 0) {
                verify(chr).prepareDeathCount((int) e[6]);
            } else {
                verify(chr, never()).prepareDeathCount(anyInt());
            }
            if (e[8] != null) {
                verify(sm).setNextInstanceProperty((String) e[8], (int) e[9]);
            } else {
                verify(sm, never()).setNextInstanceProperty(any(), any());
            }
            verify(chr, never()).dispose();
        }
    }

    @Test
    public void noBossPartyMapIsAnswered() {
        BossUiEntry.press(chr, LOTUS, NORMAL, false, null);
        verify(chr).chatMessage("That boss can't be entered from the boss window yet.");
        assertRefused();
    }

    @Test
    public void normalZakumWithoutTheEyeWaitsForTheNoticesOk() {
        Party party = party(1, true);
        when(sm.getParty()).thenReturn(party);
        when(party.getPartyMembersInSameField(chr)).thenReturn(Collections.emptySet());
        when(sm.checkParty(any(), anyInt())).thenReturn(true);
        when(sm.canHold(4001017)).thenReturn(true);
        when(chr.getFieldID()).thenReturn(211042300);
        BossUiEntry.press(chr, 1, 1, false, new int[]{211042300, 50});
        ArgumentCaptor<BossUiEntry.Pending> pending = ArgumentCaptor.forClass(BossUiEntry.Pending.class);
        verify(chr, Mockito.times(2)).setBossUiPending(pending.capture());
        assertEquals(new BossUiEntry.Pending(1, 1, 14), pending.getValue());
        verify(sm, never()).warpInstanceIn(anyInt(), anyInt(), anyBoolean());

        when(chr.getBossUiPending()).thenReturn(pending.getValue());
        OutPacket ok = new OutPacket();
        new BossUiPacket.NoticeAnswer(BossUiEntry.MISSING_ITEM_EVENT, new BossUiPacket.Request(1, false, 1),
                pending.getValue().noticeId(), true).encode(ok);
        UserHandler.handleBossUiNoticeAnswer(chr, new InPacket(ok.getData()));
        verify(sm).giveItem(4001017);
        verify(sm).warpInstanceIn(280030100, 0, true);
    }
}
