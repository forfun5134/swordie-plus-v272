package net.swordie.ms.life.mob;

import net.swordie.ms.life.drop.DropInfo;
import org.junit.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class GrindstonePersonalDropTest {
    private static final int HEROIC_KALOS = 8881038;
    private static final int LIFE = 2539001;
    private static final int OTHER = 2633914;

    private static Set<DropInfo> drops() {
        Set<DropInfo> s = new HashSet<>();
        s.add(new DropInfo(LIFE, 330, 1, 1));
        s.add(new DropInfo(OTHER, 5000, 1, 1));
        return s;
    }

    @Test
    public void heroicKillGivesEachFighterTheirOwnAndNoSharedCopy() {
        Set<DropInfo> shared = drops();
        List<DropInfo> personal = Mob.takePersonalRewards(HEROIC_KALOS, shared, true);
        assertEquals(1, personal.size());
        assertEquals(LIFE, personal.get(0).getItemID());
        assertEquals(330, personal.get(0).getChance());
        assertEquals(1, shared.size());
        assertTrue(shared.stream().noneMatch(d -> d.getItemID() == LIFE));
    }

    @Test
    public void interactiveKillStaysShared() {
        Set<DropInfo> shared = drops();
        assertTrue(Mob.takePersonalRewards(HEROIC_KALOS, shared, false).isEmpty());
        assertEquals(2, shared.size());
    }
}
