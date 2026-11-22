package net.swordie.ms.client.character;

import net.swordie.ms.client.character.BurningRewards.Reward;
import net.swordie.ms.client.character.BurningWindows.Kind;
import net.swordie.ms.constants.FeatureValues;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.constants.ServerFeatures.Scope;
import org.junit.Test;
import org.w3c.dom.Element;

import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/** Burning level rewards and the Burning passives. */
public class BurningRewardsTest {

    private static CharacterStat burning(int type, int level) {
        CharacterStat cs = new CharacterStat(false);
        cs.setJob(212);
        cs.setLevel(level);
        cs.setBurningType(type);
        cs.setBurningStartLevel(10);
        return cs;
    }

    static FeatureValues settings(Feature... on) {
        Map<Feature, Object> m = new EnumMap<>(Feature.class);
        for (Feature f : Feature.values()) {
            if (f.getScope() == Scope.WORLD) {
                m.put(f, f.getDefaultValue());
            }
        }
        for (Feature f : on) {
            m.put(f, true);
        }
        return new FeatureValues(m);
    }

    private static List<Integer> levels(List<Reward> rewards) {
        return rewards.stream().map(Reward::level).toList();
    }

    @Test
    public void aHyperCharacterGetsTheRewardsOfTheLevelsItReaches() {
        List<Reward> due = BurningRewards.due(burning(BurningModule.TYPE_HYPER_MAX, 205), 199, 205);
        assertEquals(List.of(200, 200, 200, 200), levels(due));
        assertEquals(List.of(1712001, 2439429, 2631527, 2637998), due.stream().map(Reward::item).sorted().toList());
        assertEquals(5, BurningRewards.due(burning(BurningModule.TYPE_HYPER_CHALLENGER, 31), 29, 31).size());
        assertEquals(Kind.HYPER, due.get(0).kind());
    }

    @Test
    public void past260TheRewardsAreBurningBeyonds() {
        List<Reward> due = BurningRewards.due(burning(BurningModule.TYPE_HYPER_MAX, 262), 259, 262).stream()
                .sorted(Comparator.comparingInt(Reward::level)).toList();
        assertEquals(List.of(260, 260, 261, 262), levels(due));
        assertEquals(Kind.HYPER, due.get(0).kind());
        assertEquals(Kind.BEYOND, due.get(2).kind());
        assertEquals(2637338, due.get(2).item());
    }

    @Test
    public void beyondGiftsFollowTheWindowTable() {
        assertEquals(2639960, BurningRewards.beyondRewardsOf(265).get(0).item());
        assertEquals(List.of(2639961, 2639895),
                BurningRewards.beyondRewardsOf(270).stream().map(Reward::item).toList());
        assertEquals(List.of(2832285, 2637338, 2832287),
                BurningRewards.beyondRewardsOf(280).stream().map(Reward::item).toList());
        assertTrue(BurningRewards.beyondRewardsOf(281).isEmpty());
        assertEquals("611", BurningRewards.beyondKey(261, 0));
        assertEquals("702", BurningRewards.beyondKey(270, 1));
        assertEquals("803", BurningRewards.beyondKey(280, 2));
    }

    @Test
    public void beyondGiftsFollowTheWindowTable() {
        assertEquals(2639960, BurningRewards.beyondRewardsOf(265).get(0).item());
        assertEquals(List.of(2639961, 2639895),
                BurningRewards.beyondRewardsOf(270).stream().map(Reward::item).toList());
        assertEquals(List.of(2832285, 2637338, 2832287),
                BurningRewards.beyondRewardsOf(280).stream().map(Reward::item).toList());
        assertTrue(BurningRewards.beyondRewardsOf(281).isEmpty());
        assertEquals("611", BurningRewards.beyondKey(261, 0));
        assertEquals("702", BurningRewards.beyondKey(270, 1));
        assertEquals("803", BurningRewards.beyondKey(280, 2));
    }

    @Test
    public void nothingWithoutBurningOrForTera() {
        assertTrue(BurningRewards.due(burning(BurningModule.TYPE_NONE, 205), 199, 205).isEmpty());
        assertTrue(BurningRewards.due(burning(BurningModule.TYPE_TERA, 150), 140, 150).isEmpty());
        CharacterStat ended = burning(BurningModule.TYPE_HYPER_MAX, 205);
        ended.setBurningEnded(true);
        assertTrue(BurningRewards.due(ended, 199, 205).isEmpty());
    }

    @Test
    public void everyRewardItemIsInTheGameData() {
        List<Element> names = List.of(WzXml.root("String.wz/Consume.img.xml"), WzXml.root("String.wz/Etc.img.xml"),
                WzXml.root("String.wz/Eqp.img.xml"));
        for (Reward r : BurningRewards.all()) {
            if (r.isSolErda()) {
                continue;
            }
            String id = String.valueOf(r.item());
            Element named = names.stream().map(n -> WzXml.find(n, id)).filter(e -> e != null).findFirst().orElse(null);
            assertNotNull("item " + id, named);
            assertEquals("item " + id, r.note(), WzXml.value(named, "name"));
        }
    }

    @Test
    public void theBurningPassivesFollowTheLevelAndTheSettings() {
        FeatureValues all = settings(Feature.BURNING_SKILLS, Feature.HYPER_BLINK);
        assertEquals(Set.of(80000936), BurningSkills.wanted(burning(BurningModule.TYPE_HYPER_MAX, 150), all));
        assertEquals(Set.of(80000936, 80000937), BurningSkills.wanted(burning(BurningModule.TYPE_HYPER_MAX, 210), all));
        assertEquals(Set.of(80000940), BurningSkills.wanted(burning(BurningModule.TYPE_HYPER_MAX, 265), all));
        assertEquals(Set.of(80000940), BurningSkills.wanted(burning(BurningModule.TYPE_BEYOND, 265), all));
        assertEquals(Set.of(), BurningSkills.wanted(burning(BurningModule.TYPE_TERA, 150), all));
        assertEquals(Set.of(), BurningSkills.wanted(burning(BurningModule.TYPE_HYPER_MAX, 210), settings()));
        assertEquals(Set.of(80000937), BurningSkills.wanted(burning(BurningModule.TYPE_HYPER_MAX, 210),
                settings(Feature.HYPER_BLINK)));
        CharacterStat ended = burning(BurningModule.TYPE_HYPER_MAX, 210);
        ended.setBurningEnded(true);
        assertEquals(Set.of(), BurningSkills.wanted(ended, all));
        assertEquals(Set.of(80000936, 80000937, 80000940), BurningSkills.all());
    }
}
