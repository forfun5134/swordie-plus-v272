package net.swordie.ms.life.mob;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.union.Union;
import net.swordie.ms.loaders.containerclasses.ItemInfo;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.FeatureValues;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.life.drop.DropInfo;
import net.swordie.ms.life.drop.RareDropEffect;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.containerclasses.FieldInfo;
import net.swordie.ms.loaders.containerclasses.MobInfo;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.util.Position;
import net.swordie.ms.world.WorldType;
import net.swordie.ms.world.field.Field;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.mockito.MockedStatic;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mockStatic;

/** A kill that drops a lit item plays MOB_REWARD_EFFECT once for that monster, also when auto-loot drops silently. */
public class RareDropBurstKillTest {
    private static final int MOB = 8950102;
    private static final int MARK_OF_DESTRUCTION = 2644202;
    private static final int EXCEPTIONAL_HAMMER_BELT = 2644204;

    @Rule
    public StandInDatabase db = new StandInDatabase();

    private final Map<Integer, ItemInfo> saved = new HashMap<>();
    private java.lang.reflect.Field itemOffsets;
    private Object oldItemOffsets;

    @Before
    public void items() throws ReflectiveOperationException {
        itemOffsets = ItemData.class.getDeclaredField("itemOffsets");
        itemOffsets.setAccessible(true);
        oldItemOffsets = itemOffsets.get(null);
        itemOffsets.set(null, new HashMap<Integer, Integer>());
        for (int id : new int[]{MARK_OF_DESTRUCTION, EXCEPTIONAL_HAMMER_BELT}) {
            saved.put(id, ItemData.getItems().get(id));
            ItemInfo info = new ItemInfo();
            info.setItemId(id);
            info.setInvType(InvType.CONSUME);
            info.setSlotMax(100);
            ItemData.addItemInfo(info);
        }
    }

    @After
    public void restore() throws ReflectiveOperationException {
        itemOffsets.set(null, oldItemOffsets);
        saved.forEach((id, info) -> {
            if (info == null) {
                ItemData.getItems().remove(id);
            } else {
                ItemData.addItemInfo(info);
            }
        });
    }

    @Test
    public void silentAutoLootKillsStillPlayOneBurstPerMonster() {
        assertTrue(RareDropEffect.shows(MARK_OF_DESTRUCTION) && RareDropEffect.shows(EXCEPTIONAL_HAMMER_BELT));
        assertEquals(2, bursts(true));
    }

    @Test
    public void groundDropKillsPlayOneBurstPerMonster() {
        assertEquals(2, bursts(false));
    }

    private int bursts(boolean silentAutoLoot) {
        Map<Feature, Object> values = new EnumMap<>(FeatureOverrides.worldScope(ServerFeatures.defaults()));
        values.put(Feature.AUTO_LOOT, silentAutoLoot);
        values.put(Feature.AUTO_LOOT_BOSS, silentAutoLoot);
        values.put(Feature.SILENT_LOOT, silentAutoLoot);
        FeatureValues settings = new FeatureValues(values);
        List<Integer> headers = new ArrayList<>();
        Field field = new Field(160000000) {
            private final FieldInfo info = new FieldInfo(160000000);

            @Override
            public FieldInfo getInfo() {
                return info;
            }

            @Override
            public void broadcastPacket(OutPacket outPacket) {
                headers.add((int) outPacket.getHeader());
            }
        };
        Char killer = WorldTestUtil.player(WorldType.Normal);
        Union union = new Union();
        union.setAccount(killer.getAccount());
        killer.getAccount().setUnion(union);
        killer.initBaseStats();
        try (MockedStatic<ServerFeatures> features = mockStatic(ServerFeatures.class, CALLS_REAL_METHODS)) {
            features.when(() -> ServerFeatures.forField(any())).thenReturn(settings);
            for (int i = 0; i < 2; i++) {
                Mob mob = new Mob(MOB) {
                    @Override
                    public MobInfo getMobInfo() {
                        return new MobInfo(MOB);
                    }
                };
                mob.setField(field);
                mob.setPosition(new Position(-146 + 50 * i, 316));
                mob.getDrops().add(new DropInfo(MARK_OF_DESTRUCTION, 1_000_000));
                mob.getDrops().add(new DropInfo(EXCEPTIONAL_HAMMER_BELT, 1_000_000));
                mob.addDamage(killer, 38081);
                mob.dropDrops(true);
            }
        }
        assertEquals(4, field.getDrops().stream().filter(d -> d.hasRewardEffect()).count());
        return (int) headers.stream().filter(h -> h == OutHeader.MOB_REWARD_EFFECT.getValue()).count();
    }
}
