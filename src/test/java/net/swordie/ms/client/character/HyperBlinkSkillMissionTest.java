package net.swordie.ms.client.character;

import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelOutboundHandlerAdapter;
import io.netty.channel.ChannelPromise;
import io.netty.channel.embedded.EmbeddedChannel;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.enums.QuestStatus;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * The skill mission's SP part, as Spiegelmann words it on GMS v272: "you already assigned your Skill Points or enabled
 * Auto-Assign upon Level Up". SP the skills can't take (Mo Xuan's extra SP) never blocks a character with Auto-Assign on.
 */
public class HyperBlinkSkillMissionTest {

    private static final String SP = "sp";

    private static Char character(int unspentSp, boolean autoAssign) {
        Char chr = new Char();
        chr.setAvatarData(new AvatarData());
        CharacterStat cs = new CharacterStat(true);
        cs.setLevel(15);
        cs.getExtendSP().setSpToJobLevel(1, unspentSp);
        chr.getAvatarData().setCharacterStat(cs);
        chr.setId(1000001);
        chr.setQuestManager(new QuestManager(chr));
        Quest mission = new Quest(HyperBlink.SKILL_QUEST, QuestStatus.NotStarted);
        chr.getQuestManager().addCustomQuest(mission);
        mission.setStatus(QuestStatus.Started);
        if (autoAssign) {
            AutoSkillPointModule.setDefaultOn(chr);
        }
        EmbeddedChannel channel = new EmbeddedChannel(new ChannelOutboundHandlerAdapter() {
            @Override
            public void write(ChannelHandlerContext context, Object message, ChannelPromise promise) {
                promise.setSuccess();
            }
        });
        Client client = new Client(channel, new byte[4], new byte[4]);
        client.setChr(chr);
        client.setFieldTestGate(true);
        chr.setClient(client);
        return chr;
    }

    @Test
    public void leftoverSpWithAutoAssignOnMeetsIt() {
        Char chr = character(3, true);
        assertTrue(HyperBlink.check(chr, HyperBlink.SKILL_QUEST, SP, false));
        assertEquals("1", chr.getScriptManager().getQRValue(HyperBlink.SKILL_QUEST, SP));
    }

    @Test
    public void allSpSpentMeetsIt() {
        assertTrue(HyperBlink.check(character(0, false), HyperBlink.SKILL_QUEST, SP, false));
    }

    @Test
    public void leftoverSpWithAutoAssignOffWaits() {
        Char chr = character(3, false);
        assertFalse(HyperBlink.check(chr, HyperBlink.SKILL_QUEST, SP, false));
    }
}
