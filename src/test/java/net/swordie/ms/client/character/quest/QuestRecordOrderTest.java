package net.swordie.ms.client.character.quest;

import net.swordie.ms.enums.QuestStatus;
import org.junit.Assert;
import org.junit.Test;

/** Quest records keep GMS v272's key order as keys are added (gms-1111-v272-1111-night 2234 Channel 1). */
public class QuestRecordOrderTest {

    private static Quest record(String value) {
        Quest quest = new Quest(1, QuestStatus.Started);
        quest.setQrValue(value);
        return quest;
    }

    /** As a script sets a key (ScriptManagerImpl.setQuestEx): the record read back, the key put, the record written. */
    private static void set(Quest quest, String key, String value) {
        quest.getProperties().clear();
        quest.convertQRValueToProperties();
        quest.getProperties().put(key, value);
        quest.setQRValueToProperties();
    }

    /** 37215 at 22:37:14.261, 22:37:28.753 and 22:38:37.882: each new key lands where GMS's table puts it. */
    @Test
    public void toMapleWorldRecordGrowsAsGms() {
        Quest quest = record("first=end");
        set(quest, "talk", "1");
        Assert.assertEquals("talk=1;first=end", quest.getQRValue());
        set(quest, "NpcSpeech", "10121251");
        Assert.assertEquals("talk=1;NpcSpeech=10121251;first=end", quest.getQRValue());
        set(quest, "NpcSpeech", "10121251/10121022/13000073");
        set(quest, "exp", "give");
        Assert.assertEquals("exp=give;talk=1;NpcSpeech=10121251/10121022/13000073;first=end", quest.getQRValue());
    }

    /** 37216 at 22:39:32.332 and 22:40:25.325. */
    @Test
    public void felKingRecordGrowsAsGms() {
        Quest quest = record("exp=give");
        set(quest, "dir", "done");
        Assert.assertEquals("dir=done;exp=give", quest.getQRValue());
        set(quest, "mp", "end");
        Assert.assertEquals("dir=done;exp=give;mp=end", quest.getQRValue());
    }

    /** 101563: chGu and alGu share a bucket; the key added later comes first. */
    @Test
    public void newerKeyLeadsItsBucket() {
        Quest quest = record("alWh=1;soulUI=1;alExch=1;chFr=1;alMe=1;alPa=1;alGu=1;alAl=1");
        set(quest, "chGu", "1");
        Assert.assertEquals("alWh=1;soulUI=1;alExch=1;chFr=1;alMe=1;alPa=1;chGu=1;alGu=1;alAl=1", quest.getQRValue());
    }

    /** A record read back (from the database or a reload) keeps its order, ties included. */
    @Test
    public void readingKeepsTheOrder() {
        String gms = "alWh=1;soulUI=1;alExch=1;chFr=1;alMe=1;alPa=1;chGu=1;alGu=1;chAl=1;alAl=1";
        Quest quest = record(gms);
        quest.convertQRValueToProperties();
        Assert.assertEquals(gms, quest.getQRValue());
        Assert.assertEquals("1", quest.getProperty("alGu"));
        Assert.assertEquals(gms, quest.getQRValue());
    }
}
