package net.swordie.ms.client.character.quest;

import net.swordie.ms.enums.QuestStatus;
import org.junit.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** The locked edits of a record write it back in GMS's key order (QuestRecordOrder), as the map edits they replace did. */
public class QuestPropertyWriteBackTest {

    private static Quest converted(String value) {
        Quest quest = new Quest(1, QuestStatus.Started);
        quest.setQrValue(value);
        quest.convertQRValueToProperties();
        return quest;
    }

    private static Map<String, String> values(String... keyValues) {
        Map<String, String> values = new LinkedHashMap<>();
        for (int i = 0; i < keyValues.length; i += 2) {
            values.put(keyValues[i], keyValues[i + 1]);
        }
        return values;
    }

    @Test
    public void setPropertiesPutsTheNewKeysWhereGmsDoesInOneWrite() {
        Quest quest = converted("exp=give;talk=1");
        quest.setProperties(values("run", "2", "lv", "3", "floor", "4"));
        assertEquals("exp=give;talk=1;lv=3;run=2;floor=4", quest.getQRValue());
        assertEquals(List.of("exp", "talk", "run", "lv", "floor"), List.copyOf(quest.getProperties().keySet()));
    }

    @Test
    public void replacePropertiesKeepsOnlyTheValues() {
        Quest quest = converted("a=1;b=2;c=3");
        quest.replaceProperties(values("run", "1", "c", "9", "lv", "2", "floor", "3"));
        assertEquals("lv=2;c=9;run=1;floor=3", quest.getQRValue());
        assertEquals(List.of("run", "c", "lv", "floor"), List.copyOf(quest.getProperties().keySet()));
    }

    @Test
    public void removePropertiesIfWritesTheRestBack() {
        Quest quest = converted("slot3=0;maxmpp=3;z=2;slot1=5;k=1");
        assertEquals("z=2;k=1;maxmpp=3;slot1=5;slot3=0", quest.getQRValue());
        quest.removePropertiesIf(k -> !k.equals("maxmpp") && !k.startsWith("slot"));
        assertEquals("maxmpp=3;slot1=5;slot3=0", quest.getQRValue());
        assertEquals(List.of("slot3", "maxmpp", "slot1"), List.copyOf(quest.getProperties().keySet()));
    }

    @Test
    public void resetRecordDropsTheOldKeys() {
        Quest quest = converted("a=1;b=2");
        quest.resetRecord("x=1");
        assertEquals("x=1", quest.getQRValue());
        assertTrue(quest.getProperties().isEmpty());
        assertEquals("1", quest.getProperty("x"));
        assertEquals(List.of("x"), List.copyOf(quest.getProperties().keySet()));

        quest.resetRecord("");
        assertEquals("", quest.getQRValue());
        assertTrue(quest.getProperties().isEmpty());
        assertFalse(quest.hasProperty("x"));
    }

    @Test
    public void removePropertyWritesBackOnlyWhenTheKeyWasThere() {
        Quest quest = new Quest(1, QuestStatus.Started);
        quest.setQrValue("k=1;z=2");
        quest.convertQRValueToProperties();
        String written = quest.getQRValue();
        quest.setQrValue("k=1;z=2");
        assertFalse(quest.removeProperty("absent"));
        assertEquals("k=1;z=2", quest.getQRValue());
        assertTrue(quest.removeProperty("k"));
        assertEquals("z=2", quest.getQRValue());
        assertEquals("z=2;k=1", written);
    }
}
