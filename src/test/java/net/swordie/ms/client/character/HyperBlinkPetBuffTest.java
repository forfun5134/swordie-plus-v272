package net.swordie.ms.client.character;

import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelOutboundHandlerAdapter;
import io.netty.channel.ChannelPromise;
import io.netty.channel.embedded.EmbeddedChannel;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.items.PetItem;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.handlers.life.PetHandler;
import net.swordie.ms.life.pet.Pet;
import net.swordie.ms.life.pet.PetSkill;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.world.field.Field;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * [Hyper Blink] Allies Have Your Back (102431): the hat's own buff, Hyper Blink: Mystical Power of the Hat (80003566),
 * which GMS v272 gives at the start of the skill mission, goes into the pet's Auto Buff slot and meets petBuff.
 */
public class HyperBlinkPetBuffTest {

    private static final int SNAIL = 5002680;
    private static final int WARRIOR = 100;

    private static Char character(List<Object> sent) {
        Char chr = new Char();
        chr.setAvatarData(new AvatarData());
        CharacterStat cs = new CharacterStat(true);
        cs.setJob(WARRIOR);
        cs.setLevel(15);
        chr.getAvatarData().setCharacterStat(cs);
        chr.setId(1000001);
        chr.setQuestManager(new QuestManager(chr));
        chr.setSkills(ConcurrentHashMap.newKeySet());
        chr.getInventories().forEach(inv -> inv.setChr(chr));
        EmbeddedChannel channel = new EmbeddedChannel(new ChannelOutboundHandlerAdapter() {
            @Override
            public void write(ChannelHandlerContext context, Object message, ChannelPromise promise) {
                sent.add(message);
                promise.setSuccess();
            }
        });
        Client client = new Client(channel, new byte[4], new byte[4]);
        client.setChr(chr);
        client.setFieldTestGate(true);
        chr.setClient(client);
        chr.setField(new Field(HyperBlink.FIELD));
        return chr;
    }

    private static void started(Char chr, int questId) {
        chr.getQuestManager().getQuests().put(questId, new Quest(questId, QuestStatus.Started));
    }

    @Test
    public void theHatSkillGoesIntoThePetsAutoBuff() {
        GameDataAssume.dats();
        List<Object> sent = new ArrayList<>();
        Char chr = character(sent);
        started(chr, HyperBlink.SKILL_QUEST);
        HyperBlink.onFieldEnter(chr);
        assertTrue("the hat gives its skill", chr.hasSkill(HyperBlink.MYSTICAL_POWER_OF_THE_HAT));
        assertFalse(SkillData.isLeftOutOfSkillRecords(HyperBlink.MYSTICAL_POWER_OF_THE_HAT));

        Item item = ItemData.getItemDeepCopy(SNAIL);
        assertNotNull(item);
        PetItem petItem = (PetItem) item;
        assertTrue("the Snail has Auto Buff", petItem.hasPetSkill(PetSkill.AUTO_BUFF));
        Pet pet = new Pet(SNAIL, chr.getId());
        pet.setItem(petItem);
        pet.setIdx(0);
        chr.addPet(pet);
        started(chr, HyperBlink.PET_QUEST);

        OutPacket request = new OutPacket();
        request.encodeInt(0);
        request.encodeInt(0);
        request.encodeInt(HyperBlink.MYSTICAL_POWER_OF_THE_HAT);
        request.encodeByte(0);
        PetHandler.handleUserRegisterPetAutoBuffRequest(chr, new InPacket(request.getData()));
        assertEquals(HyperBlink.MYSTICAL_POWER_OF_THE_HAT, petItem.getAutoBuffSkill());
        assertEquals("1", chr.getScriptManager().getQRValue(HyperBlink.PET_QUEST, HyperBlink.PET_BUFF_KEY));
    }
}
