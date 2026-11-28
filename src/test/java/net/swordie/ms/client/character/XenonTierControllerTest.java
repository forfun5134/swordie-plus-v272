package net.swordie.ms.client.character;

import net.swordie.ms.client.character.avatar.AvatarLook;
import net.swordie.ms.client.character.avatar.EarStyle;
import net.swordie.ms.client.character.items.BodyPart;
import net.swordie.ms.client.character.items.Equip;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.union.Union;
import net.swordie.ms.connection.db.IdAssigner;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.JobConstants.JobEnum;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.containerclasses.EquipItemInfo;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.util.Position;
import net.swordie.ms.world.Channel;
import net.swordie.ms.world.WorldType;
import net.swordie.ms.world.field.Field;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

/**
 * Xenon's Dual, Quad and Hexa Core Controllers can't be unequipped (unchangeable), so each job advancement swaps the worn
 * Controller for the tier's one, as the Demon's Force Shields and Angelic Buster's Soul Rings are.
 */
public class XenonTierControllerTest {
    /** Character.wz Weapon 0135300x info: reqJob 24, reqLevel 10 / 30 / 60 / 100. */
    private static final int[][] CONTROLLERS = {{1353001, 10}, {1353002, 30}, {1353003, 60}, {1353004, 100}};
    private static final int THIEF_AND_PIRATE = 24;
    private static final int XENON_FINAL_JOB = JobEnum.XENON_4.getJobId();

    @Rule public StandInDatabase db = new StandInDatabase();

    private final Map<Integer, EquipItemInfo> savedEquips = new HashMap<>();

    @Before public void seed() {
        FeatureOverrides.setWorld(WorldId.Bera.getVal(), Map.of());
        Item.setIdAssigner(new IdAssigner<>(Item.class));
        for (int[] c : CONTROLLERS) {
            savedEquips.put(c[0], ItemData.getEquips().get(c[0]));
            var info = new EquipItemInfo();
            info.setItemId(c[0]);
            info.setrJob((short) THIEF_AND_PIRATE);
            info.setrLevel((short) c[1]);
            info.setOptions(List.of(0, 0, 0, 0, 0, 0, 0));
            ItemData.getEquips().put(c[0], info);
        }
    }

    @After public void restore() {
        FeatureOverrides.clear();
        savedEquips.forEach((id, info) -> {
            if (info == null) {
                ItemData.getEquips().remove(id);
            } else {
                ItemData.getEquips().put(id, info);
            }
        });
    }

    private static Char xenon() {
        Char chr = WorldTestUtil.player(WorldType.Normal);
        chr.setSkills(ConcurrentHashMap.newKeySet());
        chr.setPosition(new Position(0, 0));
        var look = new AvatarLook(true);
        look.setEarStyle(EarStyle.Normal);
        chr.getAvatarData().setAvatarLook(look);
        var field = new Field(100000000);
        field.setChannelInstance(new Channel(WorldId.Bera, 1));
        chr.setField(field);
        var union = new Union();
        union.setPresets(3);
        union.setUnionBoards(new ArrayList<>());
        union.setAccount(chr.getAccount());
        chr.getAccount().setUnion(union);
        var cs = chr.getAvatarData().getCharacterStat();
        cs.setJob(JobEnum.XENON_1.getJobId());
        cs.setLevel(CONTROLLERS[CONTROLLERS.length - 1][1]);
        Equip worn = ItemData.getEquipDeepCopy(CONTROLLERS[0][0], false);
        worn.setBagIndex(BodyPart.Shield.getVal());
        chr.getEquippedInventory().addItem(worn);
        return chr;
    }

    private static int wornSecondary(Char chr) {
        Item worn = chr.getEquippedInventory().getItemBySlot(BodyPart.Shield.getVal());
        assertNotNull("a Controller is worn", worn);
        return worn.getItemId();
    }

    private static long owned(Char chr, int itemId) {
        return chr.getInventories().stream().flatMap(inv -> inv.getItems().stream())
                .filter(i -> i.getItemId() == itemId).count();
    }

    @Test public void eachAdvancementWearsTheTiersController() {
        Char chr = xenon();
        List<Integer> path = JobPathModule.getJobPath(XENON_FINAL_JOB);
        int[] jobs = {JobEnum.XENON_2.getJobId(), JobEnum.XENON_3.getJobId(), JobEnum.XENON_4.getJobId()};
        for (int tier = 2; tier <= 4; tier++) {
            int job = jobs[tier - 2];
            chr.getAvatarData().getCharacterStat().setJob(job);
            JobPathModule.giveClassAdvancementItems(chr, path, path.indexOf(job));

            int expected = CONTROLLERS[tier - 1][0];
            int previous = CONTROLLERS[tier - 2][0];
            assertEquals("job " + job + " wears its Controller", expected, wornSecondary(chr));
            assertEquals("the old Controller is gone", 0, owned(chr, previous));
            assertEquals("one Controller of the tier", 1, owned(chr, expected));
        }
    }
}
