package net.swordie.ms.client.character;

import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.world.field.Field;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

/**
 * Spiegelmann offers his help with the door (record 102448 95=1) from its first hit: at 1 damage a hit (PDRate 130)
 * its 95% mark never comes.
 */
public class HyperBlinkDoorHelpTest {

    private static final long DOOR_HP = 70000000;

    private static Mob door(Char chr) {
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.setQuestManager(new QuestManager(chr));
        chr.getQuestManager().getQuests().put(HyperBlinkMissions.DOOR_QUEST,
                new Quest(HyperBlinkMissions.DOOR_QUEST, QuestStatus.Started));
        Field hat = new Field(HyperBlink.FIELD) {
            @Override
            public List<Char> getChars() {
                return List.of(chr);
            }
        };
        Mob door = new Mob(HyperBlinkMissions.DOOR);
        door.setField(hat);
        door.setMaxHp(DOOR_HP);
        return door;
    }

    private static Char character() {
        return new Char() {
            @Override
            public void write(OutPacket outPacket) {
            }
        };
    }

    private static String hint(Char chr) {
        return chr.getScriptManager().getQRValue(HyperBlinkMissions.DOOR_QUEST, "95");
    }

    @Test
    public void theFirstHitThatBarelyMarksTheDoorBringsTheHelp() {
        Char chr = character();
        Mob door = door(chr);
        door.setHp(DOOR_HP - 1);
        HyperBlinkMissions.onMobHp(door);
        assertEquals("1", hint(chr));
    }

    @Test
    public void anUnhurtDoorBringsNothing() {
        Char chr = character();
        Mob door = door(chr);
        door.setHp(DOOR_HP);
        HyperBlinkMissions.onMobHp(door);
        assertNull(hint(chr));
    }

    @Test
    public void aBrokenDoorBringsNoHelp() {
        Char chr = character();
        Mob door = door(chr);
        door.setHp(0);
        HyperBlinkMissions.onMobHp(door);
        assertNull(hint(chr));
    }

    @Test
    public void theHelpAlreadyGivenIsNotOfferedAgain() {
        Char chr = character();
        Mob door = door(chr);
        chr.getScriptManager().setQRValue(HyperBlinkMissions.DOOR_QUEST, "95", "2");
        door.setHp(DOOR_HP - 1);
        HyperBlinkMissions.onMobHp(door);
        assertEquals("2", hint(chr));
    }
}
