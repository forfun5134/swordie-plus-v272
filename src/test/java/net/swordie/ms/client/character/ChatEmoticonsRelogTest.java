package net.swordie.ms.client.character;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.emoticons.ChatEmoticonData;
import net.swordie.ms.client.character.emoticons.ChatEmoticons;
import net.swordie.ms.client.character.emoticons.ChatEmoticonsGoldenTest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.orm.dao.QuestManagerDao;
import net.swordie.orm.dao.SworDaoFactory;
import org.junit.After;
import org.junit.Assume;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.io.IOException;
import java.util.Map;

import static org.junit.Assert.assertEquals;

/**
 * The emoticon section of the login CharacterData (F56) for a character whose default groups were granted on an earlier
 * login: saved, loaded into a new character and encoded as SET_FIELD encodes it, it is GMS's 1180-byte section.
 */
public class ChatEmoticonsRelogTest {

    @Rule public StandInDatabase database = new StandInDatabase();

    @Before
    public void setUp() {
        database.keepTables("questmanagers", "quests");
        FeatureOverrides.setWorld(WorldId.Bera.getVal(), Map.of());
    }

    @After
    public void restore() {
        FeatureOverrides.clear();
    }

    private static Char player(QuestManager qm) {
        Char chr = new Char();
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.setQuestManager(qm);
        qm.setChr(chr);
        chr.getInventories().forEach(inv -> inv.setChr(chr));
        chr.setId(101);
        chr.getAvatarData().getCharacterStat().setName("EmoteTest");
        chr.setAccount(new Account(201, WorldId.Bera.getVal()));
        return chr;
    }

    private static String loginSection(Char chr) throws IOException {
        OutPacket out = new OutPacket();
        CharEncoder.encodeV271Minimal(chr, out);
        CharDataGrammar.Walk walk = CharDataGrammar.load().walk(out.getData());
        walk.characterData();
        walk.end();
        CharDataGrammar.Span f56 = walk.span("f56");
        StringBuilder hex = new StringBuilder();
        for (int i = f56.start; i < f56.end; i++) {
            hex.append(String.format("%02X", out.getData()[i] & 0xff));
        }
        return hex.toString();
    }

    @Test
    public void aLoginAfterTheGrantsCarriesTheDefaultGroups() throws IOException {
        GameDataAssume.wz();
        Assume.assumeFalse("UI.wz has no ChatEmoticon.img", ChatEmoticonData.groups().isEmpty());
        QuestManager first = new QuestManager();
        Char chr = player(first);
        assertEquals(ChatEmoticonsGoldenTest.NEW_CHARACTER_SECTION, loginSection(chr));
        ChatEmoticons.grantDefaults(chr);
        ((QuestManagerDao) SworDaoFactory.getByClass(QuestManager.class)).saveOrUpdate(first);

        QuestManager loaded = new QuestManager();
        loaded.setId(first.getId());
        Char relogged = player(loaded);

        assertEquals(ChatEmoticonsGoldenTest.GMS_SECTION, loginSection(relogged));
    }
}
