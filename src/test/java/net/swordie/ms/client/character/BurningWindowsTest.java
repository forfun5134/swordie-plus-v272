package net.swordie.ms.client.character;

import net.swordie.ms.client.character.BurningWindows.Kind;
import net.swordie.ms.client.character.BurningWindows.Window;
import org.junit.Test;
import org.w3c.dom.Element;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/** The burning events of the v272 client: the table, the levels they give, and the table against Etc.wz. */
public class BurningWindowsTest {

    private static CharacterStat burning(int type, int level, int startLevel) {
        CharacterStat cs = new CharacterStat(false);
        cs.setJob(112);
        cs.setLevel(level);
        cs.setBurningType(type);
        cs.setBurningStartLevel(startLevel);
        return cs;
    }

    @Test
    public void everyEventHasItsRow() {
        for (Kind kind : Kind.values()) {
            assertNotNull(kind.name(), BurningWindows.of(kind));
        }
        assertEquals(BurningModule.HYPER_MAX_LEVEL, BurningWindows.of(Kind.HYPER).maxLevel());
    }

    @Test
    public void burningBeyondGoesOnTo280() {
        CharacterStat cs = burning(BurningModule.TYPE_HYPER_MAX, 269, 10);
        assertEquals(1, BurningModule.getExtraLevels(cs, 270));
        assertEquals(1, BurningModule.getExtraLevels(cs, 279));
        assertEquals(0, BurningModule.getExtraLevels(cs, 280));
        assertTrue(BurningModule.isBurningNow(burning(BurningModule.TYPE_BEYOND, 275, 265)));
        assertArrayEquals(new int[]{265, 280, 1, 10}, BurningModule.getDisplay(burning(BurningModule.TYPE_BEYOND, 275, 265)));
    }

    @Test
    public void teraBurningGivesTwoLevelsTo200() {
        CharacterStat cs = burning(BurningModule.TYPE_TERA, 150, 10);
        assertEquals(2, BurningModule.getExtraLevels(cs, 150));
        assertEquals(1, BurningModule.getExtraLevels(cs, 199));
        assertEquals(0, BurningModule.getExtraLevels(cs, 201));
        assertArrayEquals(new int[]{10, 200, 2, 3}, BurningModule.getDisplay(cs));
        assertNull(BurningModule.getDisplay(burning(BurningModule.TYPE_TERA, 200, 10)));
        assertEquals(Kind.TERA, BurningModule.activeKind(cs));
    }

    @Test
    public void hyperBurningMaxStaysAsItWas() {
        CharacterStat cs = burning(BurningModule.TYPE_HYPER_MAX, 100, 10);
        assertEquals(4, BurningModule.getExtraLevels(cs, 101));
        assertEquals(2, BurningModule.getExtraLevels(cs, 258));
        assertArrayEquals(new int[]{10, 260, 4, 5}, BurningModule.getDisplay(cs));
        assertEquals(Kind.BEYOND, BurningModule.activeKind(burning(BurningModule.TYPE_HYPER_MAX, 262, 10)));
    }

    /** GMS v272 2026-11-11 2234 Channel 1: the Quanah World Leap Lethe went 10, 11 (22:36:14.516), 16, 21, ... 126. */
    @Test
    public void aQuanahWorldLeapCharacterBurnsFromLevel11As1Plus4() {
        CharacterStat cs = burning(BurningModule.TYPE_HYPER_CHALLENGER, 10, 11);
        assertEquals(0, BurningModule.getExtraLevels(cs, 11));
        assertEquals(4, BurningModule.getExtraLevels(cs, 12));
        assertEquals(4, BurningModule.getExtraLevels(cs, 122));
        assertEquals(3, BurningModule.getExtraLevels(cs, 257));
        assertArrayEquals(new int[]{11, 260, 4, 100},
                BurningModule.getDisplay(burning(BurningModule.TYPE_HYPER_CHALLENGER, 16, 11)));
    }

    /** GMS v272 friend1112b MoveToQuanahWorld 21:39:03.847: the leap character past 260 still sends 11, 260, 4, 100. */
    @Test
    public void aQuanahWorldLeapCharacterKeepsItsBlockPast260() {
        assertArrayEquals(new int[]{11, 260, 4, 100},
                BurningModule.getDisplay(burning(BurningModule.TYPE_HYPER_CHALLENGER, 265, 11)));
    }

    @Test
    public void theDialogsTypesStartTheirOwnBurning() {
        assertEquals(BurningModule.TYPE_TERA, BurningModule.typeOfClient(3));
        assertEquals(BurningModule.TYPE_HYPER_MAX, BurningModule.typeOfClient(5));
        assertEquals(BurningModule.TYPE_HYPER_MAX, BurningModule.typeOfClient(6));
        assertEquals(BurningModule.TYPE_BEYOND, BurningModule.typeOfClient(10));
        assertEquals(BurningModule.TYPE_HYPER_MAX, BurningModule.typeOfClient(1));
    }

    @Test
    public void theLoginClockIsInsideTheHyperWindow() {
        Window hyper = BurningWindows.of(Kind.HYPER);
        LocalDateTime inside = hyper.start().plusDays(3);
        assertEquals(inside, BurningModule.offerClock(inside));
        assertTrue(hyper.contains(BurningModule.offerClock(hyper.end().plusYears(1))));
        assertTrue(hyper.contains(BurningModule.offerClock(hyper.start().minusYears(1))));
    }

    @Test
    public void theTableIsTheClientsData() {
        Element etc = WzXml.root("Etc.wz/EventCharacterBurning.img.xml");
        check(etc, "Event/0", BurningWindows.of(Kind.TERA));
        assertEquals(BurningWindows.of(Kind.TERA).maxChars(), WzXml.intValue(etc, "Event/0/maxCount"));
        check(etc, "EventHyper/0", BurningWindows.of(Kind.HYPER));
        assertEquals(BurningWindows.of(Kind.HYPER).zeroMinLevel(), WzXml.intValue(etc, "EventHyper/0/exceptJob/101/minLevel"));
        Window existing = BurningWindows.of(Kind.HYPER_EXISTING);
        check(etc, "EventHyper2/0", existing);
        assertEquals(existing.startRecord(), WzXml.intValue(etc, "EventHyper2/0/startLevSet/questID"));
        assertEquals(existing.startRecordKey(), WzXml.value(etc, "EventHyper2/0/startLevSet/key"));
        assertEquals(existing.startMin(), WzXml.intValue(etc, "burningDemand/6/minLevel"));
        assertEquals(existing.startMax(), WzXml.intValue(etc, "burningDemand/6/maxLevel"));
        Window beyond = BurningWindows.of(Kind.BEYOND);
        check(etc, "BurningTypeInfo/10/Info", beyond);
        assertEquals(beyond.startMin(), WzXml.intValue(etc, "BurningTypeInfo/10/BurningDemand/minLevel"));
        assertEquals(beyond.startMax(), WzXml.intValue(etc, "BurningTypeInfo/10/BurningDemand/maxLevel"));
        assertEquals(beyond.startRecord(), WzXml.intValue(etc, "BurningTypeInfo/10/StartLevSet/questID"));
        assertEquals(BurningWindows.of(Kind.HYPER_BLINK).end(), BurningWindows.parse(WzXml.value(etc, "HyperBlink/expSkillEndTime")));
        assertEquals(BurningWindows.of(Kind.HYPER).season(), WzXml.value(etc, "EventHyper/0/season"));
        assertEquals(existing.season(), WzXml.value(etc, "EventHyper2/0/season"));
        Window challenger = BurningWindows.of(Kind.HYPER_CHALLENGER);
        check(etc, "BurningTypeInfo/100/Info", challenger);
        Set<Integer> allowed = new HashSet<>();
        for (int i = 0; WzXml.at(etc, "BurningTypeInfo/100/AllowWorldID/" + i) != null; i++) {
            allowed.add(WzXml.intValue(etc, "BurningTypeInfo/100/AllowWorldID/" + i));
        }
        assertEquals(allowed, challenger.allowWorlds());
    }

    private static void check(Element etc, String path, Window w) {
        assertEquals(path, w.minLevel(), WzXml.intValue(etc, path + "/minLevel"));
        assertEquals(path, w.maxLevel(), WzXml.intValue(etc, path + "/maxLevel"));
        assertEquals(path, w.extraLevels(), WzXml.intValue(etc, path + "/addPoint"));
        assertEquals(path, w.start(), BurningWindows.parse(WzXml.value(etc, path + "/start")));
        assertEquals(path, w.end(), BurningWindows.parse(WzXml.value(etc, path + "/end")));
    }

    @Test
    public void thePassivesAreTheSkillData() {
        Element skills = WzXml.root("Skill.wz/800009.img.xml");
        for (Kind kind : Kind.values()) {
            Window w = BurningWindows.of(kind);
            if (w.skill() > 0) {
                assertEquals("psd of " + w.skill(), "1", WzXml.value(skills, "skill/" + w.skill() + "/psd"));
            }
        }
        assertEquals("5000", WzXml.value(skills, "skill/" + BurningWindows.of(Kind.HYPER_BLINK).skill() + "/common/expR"));
    }

    @Test
    public void theEndMinuteIsInTheWindowToItsLastSecond() {
        Window w = BurningWindows.of(Kind.HYPER_CHALLENGER);
        assertNotNull(w);
        assertTrue(w.contains(w.end().plusSeconds(59)));
        assertTrue(!w.contains(w.end().plusMinutes(1)));
        assertTrue(w.contains(w.start()));
        assertTrue(!w.contains(w.start().minusSeconds(1)));
    }
}
