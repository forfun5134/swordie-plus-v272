package net.swordie.ms.client.character.challenger;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

/** The Item Burning Plus boss grid (UI.wz 2606ItemBurningPlus/boss) and its crest values. */
public class ItemBurningPlusBossTest {

    @Test
    public void bossMissionsMatchTheWindowsGrid() {
        var missions = ItemBurningPlus.bossMissions();
        assertEquals(20, missions.size());
        assertEquals(150, missions.stream().filter(m -> m.bossId().equals("LotusHard"))
                .findFirst().orElseThrow().crest());
        assertEquals(200, missions.stream().filter(m -> m.bossId().equals("Mayrin"))
                .findFirst().orElseThrow().crest());
        assertEquals(3, missions.stream().filter(m -> m.bossId().startsWith("Lucid")).count());
        assertEquals(103014, missions.stream().filter(m -> m.bossId().equals("LotusHard"))
                .findFirst().orElseThrow().quest());
    }
}
