package net.swordie.ms.client.jobs.anima;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.constants.QuestConstants;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.handlers.header.InHeader;
import net.swordie.ms.handlers.user.JobSkillHandler;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Unity's pick: the client sends the Riotous Heart form picked with the arrow keys (In 1165, 272 sender 0x142da40a0)
 * and GMS keeps it in quest-ex 1544 as 161121015=&lt;skill&gt;, which the client reads back (0x1459b1710) to turn the Riotous Heart key into Hearts United.
 */
public class RenUnitySelectTest {

    private Char chr;
    private Ren ren;
    private final Quest record = new Quest(QuestConstants.SKILL_COMMAND_LOCK_QUEST_ID_2, QuestStatus.Started);
    private final List<OutPacket> written = new ArrayList<>();

    @Before
    public void setUp() {
        chr = mock(Char.class);
        QuestManager qm = mock(QuestManager.class);
        when(chr.getQuestManager()).thenReturn(qm);
        when(chr.hasSkill(Ren.UNITY)).thenReturn(true);
        when(qm.putExKeys(eq(QuestConstants.SKILL_COMMAND_LOCK_QUEST_ID_2), any())).thenAnswer(i -> {
            record.putRecordKeys(i.getArgument(1));
            return record;
        });
        doAnswer(i -> written.add(i.getArgument(0))).when(chr).write(any(OutPacket.class));
        ren = new Ren(chr);
        when(chr.getJobHandler()).thenReturn(ren);
    }

    private void pick(String hex) {
        JobSkillHandler.handleUnitySelectRequest(chr, new InPacket(HexFormat.of().parseHex(hex)));
    }

    private String lastSent() {
        return new String(written.get(written.size() - 1).getData(), StandardCharsets.ISO_8859_1);
    }

    @Test
    public void opcodeIs1165() {
        Assert.assertEquals(1165, InHeader.UNITY_SELECT_REQUEST.getValue());
    }

    @Test
    public void heartsUnitedPickIsKeptAndSentToTheClient() {
        pick("F6829A09");
        Assert.assertEquals("161121014", record.getProperty("161121015"));
        Assert.assertEquals(1, written.size());
        Assert.assertTrue(lastSent(), lastSent().contains("161121015=161121014"));
    }

    @Test
    public void pickingRiotousHeartTurnsItBack() {
        pick("F6829A09");
        pick("ED829A09");
        Assert.assertEquals("161121005", record.getProperty("161121015"));
        Assert.assertEquals(2, written.size());
        Assert.assertTrue(lastSent(), lastSent().contains("161121015=161121005"));
    }

    @Test
    public void hexaFormsAreKeptAsSent() {
        pick("15D19A09");
        Assert.assertEquals("161141013", record.getProperty("161121015"));
        pick("11D19A09");
        Assert.assertEquals("161141009", record.getProperty("161121015"));
    }

    @Test
    public void otherSkillsAreIgnored() {
        pick("F7829A09");
        Assert.assertNull(record.getProperty("161121015"));
        Assert.assertTrue(written.isEmpty());
    }

    @Test
    public void withoutUnityNothingChanges() {
        when(chr.hasSkill(Ren.UNITY)).thenReturn(false);
        pick("F6829A09");
        Assert.assertNull(record.getProperty("161121015"));
        Assert.assertTrue(written.isEmpty());
    }
}
