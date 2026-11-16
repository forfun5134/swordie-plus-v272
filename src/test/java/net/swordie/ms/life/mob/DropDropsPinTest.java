package net.swordie.ms.life.mob;

import net.swordie.ms.constants.FeatureValues;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.life.drop.DropInfo;
import net.swordie.ms.loaders.containerclasses.FieldInfo;
import net.swordie.ms.loaders.containerclasses.MobInfo;
import net.swordie.ms.util.Position;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.Foothold;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.Assert.assertEquals;

/** A killer-less monster's drops: what goes to the field and at which rates (pinned before the method was split). */
public class DropDropsPinTest {

    private static final int MOB = 100100;

    @Test
    public void aMonsterWithNoKillerDropsItsTableAtTheBaseRates() {
        List<String> drops = new ArrayList<>();
        Field field = new Field(100000000) {
            private final FieldInfo info = new FieldInfo(100000000);

            @Override
            public FieldInfo getInfo() {
                return info;
            }

            @Override
            public void broadcastPacket(OutPacket outPacket) {
            }

            @Override
            public void drop(Set<DropInfo> dropInfos, Foothold fh, Position position, int ownerId, double mesoRate,
                             int dropRate, boolean explosive, Mob mob, boolean silent, FeatureValues settings) {
                drops.add(dropInfos.stream().map(d -> d.isMoney() ? "meso" : String.valueOf(d.getItemID())).sorted().toList() + " owner=" + ownerId + " meso=" + mesoRate + " drop=" + dropRate
                        + " silent=" + silent);
            }
        };
        Mob mob = new Mob(MOB) {
            @Override
            public MobInfo getMobInfo() {
                return new MobInfo(MOB);
            }
        };
        mob.setField(field);
        mob.setPosition(new Position(0, 0));
        mob.setFh(1);
        mob.getDrops().add(new DropInfo(4000000, 10000));
        mob.dropDrops();
        assertEquals(1, drops.size());
        assertEquals(PINNED, drops.get(0));
    }

    private static final String PINNED = "[2000000, 2000003, 4000000] owner=0 meso=100.0 drop=100 silent=false";
}
