package net.swordie.ms.client.jobs.anima;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.mockutil.GameDataAssume;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

/**
 * Wish Unending is one key that steps through the Final Imugi Spirit Sword techniques. After each step the client holds
 * the next one as pending and refuses it until the server confirms the step (client 0x145b64cd0), so a Ren who gets no
 * confirmation only ever casts Burrowing Earth.
 */
public class RenWishUnendingChainTest {

    /** The steps with a next step, as the client's table at 0x140f450b0 lists them, that it attacks with. */
    private static final int[] CONFIRMED_STEPS = {
            161111008, // Burrowing Earth
            161121004, // Ravenous Spirit
            161141002, // HEXA Burrowing Earth
            161141003, // HEXA Ravenous Spirit
    };
    /** Years Uncounted is cast before it attacks; GMS confirms the cast once, never its attacks. */
    private static final int[] CAST_STEPS = {
            161121043, // Years Uncounted
            161141004, // HEXA Years Uncounted
    };

    private List<OutPacket> sent;
    private Ren ren;

    @Before
    public void aRen() {
        sent = new ArrayList<>();
        Char chr = new Char() {
            @Override
            public void write(OutPacket outPacket) {
                sent.add(outPacket);
            }
        };
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.setQuestManager(new QuestManager(chr));
        ren = new Ren(chr);
    }

    @Test
    public void theConfirmationIsLaidOutAsTheClientReadsIt() {
        byte[] data = WvsContext.skillChainResult(161111008, true).getData();
        Assert.assertArrayEquals(new byte[]{
                (byte) 0x99, 0x02, // 665
                0, 0, 0, 0, // type 0: a step's result
                1, // accepted; 0 would roll the chain back a step
                (byte) 0xE0, 0x5B, (byte) 0x9A, 0x09, // 161111008
        }, data);
        Assert.assertEquals(665, OutHeader.SKILL_CHAIN_RESULT.getValue());
    }

    @Test
    public void everyStepWithANextStepIsConfirmedWithItsOwnId() {
        for (int skillId : CONFIRMED_STEPS) {
            sent.clear();
            ren.confirmChainStep(skillId);
            Assert.assertEquals("packets for " + skillId, 1, sent.size());
            Assert.assertArrayEquals("packet for " + skillId,
                    WvsContext.skillChainResult(skillId, true).getData(), sent.get(0).getData());
        }
    }

    @Test
    public void yearsUncountedIsConfirmedOnceOnItsCastAndNotOnEachAttack() {
        for (int skillId : CAST_STEPS) {
            sent.clear();
            ren.confirmChainStep(skillId);
            Assert.assertTrue("attack packet for " + skillId, sent.isEmpty());
            ren.confirmCastChainStep(skillId);
            Assert.assertEquals("cast packets for " + skillId, 1, sent.size());
            Assert.assertArrayEquals("cast packet for " + skillId,
                    WvsContext.skillChainResult(skillId, true).getData(), sent.get(0).getData());
        }
        for (int skillId : CONFIRMED_STEPS) {
            sent.clear();
            ren.confirmCastChainStep(skillId);
            Assert.assertTrue("cast packet for " + skillId, sent.isEmpty());
        }
    }

    @Test
    public void otherAttacksConfirmNothing() {
        int[] others = {
                161111011, // the earth shatter that follows Burrowing Earth, which isn't a step
                161110007, // the learned Burrowing Earth, which the client's table doesn't list
                161111006, // Wish Unending itself, which the client never casts as an attack
                400011154, // Blade of the Unbound Heart, the last step: the client keeps no record to confirm
                161121000, // Plum Blossom Sword: Storm
        };
        for (int skillId : others) {
            ren.confirmChainStep(skillId);
            Assert.assertTrue("packet for " + skillId, sent.isEmpty());
        }
    }

    /** AttackHandler skips the job's handleAttack for final attacks, which would lose the confirmation. */
    @Test
    public void theStepsReachTheJobsAttackHandler() {
        GameDataAssume.skills();
        for (int skillId : CONFIRMED_STEPS) {
            Assert.assertNotNull("no data for " + skillId, SkillData.getSkillInfoById(skillId));
            Assert.assertFalse(skillId + " is a final attack", SkillData.getSkillInfoById(skillId).isFinalAttack());
        }
    }
}
