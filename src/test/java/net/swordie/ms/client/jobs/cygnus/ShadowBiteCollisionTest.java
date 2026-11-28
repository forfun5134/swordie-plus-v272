package net.swordie.ms.client.jobs.cygnus;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.atom.forceatom.ForceAtom;
import net.swordie.ms.client.character.skills.info.ForceAtomInfo;
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.enums.ForceAtomEnum;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.handlers.user.SkillHandler;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.util.Position;
import net.swordie.ms.util.Rect;
import net.swordie.ms.client.character.damage.DamageCalc;
import org.junit.Rule;
import org.junit.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.HashSet;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * A Shadow Bite atom is type 42 like Erda Shower's orbs. Its collision has to reach Night Walker's handler (the Shadow
 * Bite buff, IndiePMdR). This collision is not known on GMS, so the buff on collision is inferred.
 */
public class ShadowBiteCollisionTest {

    @Rule
    public StandInDatabase db = new StandInDatabase();

    private static final int KEY = 77;

    private Char nightWalker() {
        GameDataAssume.skills();
        Char chr = new Char() {
            @Override
            public void write(OutPacket outPacket) {
            }
        };
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.getAvatarData().getCharacterStat().setJob(1412);
        chr.getAvatarData().getCharacterStat().setLevel(250);
        chr.setQuestManager(new QuestManager(chr));
        chr.setId(14200);
        chr.setAccount(new Account(14201, WorldId.Bera.getVal()));
        chr.setSkills(new HashSet<>());
        chr.setJobHandler(new NightWalker(chr));
        Skill bite = SkillData.getSkillDeepCopyById(NightWalker.SHADOW_BITE);
        bite.setCurrentLevel(1);
        chr.addSkill(bite);
        return chr;
    }

    private static InPacket collision(int skillId) {
        ByteBuffer b = ByteBuffer.allocate(64).order(ByteOrder.LITTLE_ENDIAN);
        b.putInt(1).putInt(skillId).putInt(0);
        b.putInt(KEY).put((byte) 0).putInt(5).putInt(0).putInt(14200).putInt(0).putInt(0).put((byte) 1).putInt(skillId);
        byte[] d = new byte[b.position()];
        b.flip();
        b.get(d);
        return new InPacket(d);
    }

    @Test
    public void aShadowBiteAtomCollisionGivesTheBuff() {
        Char chr = nightWalker();
        Client c = mock(Client.class);
        when(c.getChr()).thenReturn(chr);
        chr.setDamageCalc(new DamageCalc(chr, 1, 2, 3));
        ForceAtomInfo fai = new ForceAtomInfo(KEY, ForceAtomEnum.SHADOW_BITE.getInc(), 3, 2, 0, 1900, 0, 1, 0, new Position());
        chr.addForceAtom(new ForceAtom(true, chr.getId(), 5, ForceAtomEnum.SHADOW_BITE, false, 5, NightWalker.SHADOW_BITE,
                fai, new Rect(), 0, 300, new Position(), 0, new Position(), 0));
        assertNull(chr.getTemporaryStatManager().getOptByCTSAndSkill(CharacterTemporaryStat.IndiePMdR, NightWalker.SHADOW_BITE));
        SkillHandler.handleForceAtomCollision(c, collision(NightWalker.SHADOW_BITE));
        assertNotNull(chr.getTemporaryStatManager().getOptByCTSAndSkill(CharacterTemporaryStat.IndiePMdR, NightWalker.SHADOW_BITE));
        assertNull(chr.getForceAtomByKey(KEY));
    }
}
