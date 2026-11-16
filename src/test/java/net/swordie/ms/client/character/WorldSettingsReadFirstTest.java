package net.swordie.ms.client.character;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.User;
import net.swordie.ms.client.character.avatar.AvatarLook;
import net.swordie.ms.client.character.items.BodyPart;
import net.swordie.ms.client.character.items.Equip;
import net.swordie.ms.client.character.items.ItemOption;
import net.swordie.ms.client.character.modules.InventoryModule;
import net.swordie.ms.client.character.potential.CharacterPotential;
import net.swordie.ms.client.character.union.Union;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.Packet;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.enums.Stat;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.handlers.life.modules.FamiliarHandlerModule;
import net.swordie.ms.life.Familiar;
import net.swordie.ms.loaders.FamiliarOptionData;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.containerclasses.EquipItemInfo;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.world.World;
import net.swordie.ms.world.WorldType;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

/**
 * Operations that read their world's settings read them before they change anything, and a character in a world with
 * settings gets that world's values.
 */
public class WorldSettingsReadFirstTest {
    private static final int BERA = WorldId.Bera.getVal();
    private static final int LUCK = 200; // the familiar's second line (50%) is then always of its rank
    private static final int CHARM_MULTIPLIER = 3;
    private static final int FAMILIAR_ID = 9001;
    private static final int HAT = 1002142; // a template only this test puts in ItemData
    private static final int HAT_CHARM = 10;
    private static final int HONOR = 50_000;

    @Rule
    public StandInDatabase db = new StandInDatabase(); // ItemConstants reads the database as it loads

    private EquipItemInfo previousHat;
    private Object previousFamiliarOptions;

    @Before
    public void worldAndData() throws Exception {
        // the familiar's own upgrade path, and no coin payout
        FeatureOverrides.setWorld(BERA, Map.of(Feature.LUCK_BOOST, LUCK, Feature.CHARM_EXP_MULTIPLIER, CHARM_MULTIPLIER,
                Feature.HEROIC_FAMILIAR_OFFICIAL_LIKE, false, Feature.SWORDIE_COINS, false));
        EquipItemInfo hat = new EquipItemInfo();
        hat.setItemId(HAT);
        hat.setrLevel((short) 10);
        hat.setCharmEXP(HAT_CHARM);
        hat.setOptions(List.of(0, 0, 0, 0, 0, 0, 0));
        previousHat = ItemData.getEquips().put(HAT, hat);
        Map<Integer, ItemOption> lines = new HashMap<>();
        for (int id : new int[]{10001, 10002, 20001, 20002}) {
            ItemOption option = new ItemOption();
            option.setId(id);
            option.setWeight(1);
            lines.put(id, option);
        }
        previousFamiliarOptions = familiarOptions().get(null);
        familiarOptions().set(null, lines);
    }

    @After
    public void restore() throws Exception {
        if (previousHat == null) {
            ItemData.getEquips().remove(HAT);
        } else {
            ItemData.getEquips().put(HAT, previousHat);
        }
        familiarOptions().set(null, previousFamiliarOptions);
        FeatureOverrides.clear();
    }

    // ------------------------------------------------------------------------------------- familiar grade-up

    @Test
    public void familiarGradeUpRollsWithItsWorldsLuck() {
        Char chr = player(WorldId.Bera);
        Familiar familiar = familiar(chr);

        upgrade(chr);

        assertEquals(1, familiar.getGrade());
        assertEquals(0, familiar.getGradeExp());
        assertTrue("luck_boost 200 makes the second line of the new rank too",
                Arrays.stream(familiar.getOptions()).allMatch(line -> line / 10000 == 2));
    }

    // ------------------------------------------------------------------------------------- Honor EXP reroll

    @Test
    public void honorRerollWorksInItsWorld() {
        Char chr = player(WorldId.Bera);
        innerAbility(chr);
        int cost = chr.getPotentialMan().getRerollCost(0);

        assertNull(chr.getPotentialMan().rerollWithHonor(Set.of()));

        assertEquals(HONOR - cost, chr.getHonorExp());
        assertEquals(3, chr.getPotentialMan().getPotentials(0).size());
    }

    // ------------------------------------------------------------------------------------- equipping

    @Test
    public void equippingGivesTheWorldsCharmMultiplier() {
        Char chr = player(WorldId.Bera);
        Equip hat = carriedHat(chr);
        long charm = chr.getStat(Stat.charmEXP);

        assertTrue(InventoryModule.equipItem(chr, hat, hat.getBagIndex(), BodyPart.Hat.getVal()));

        assertSame(hat, chr.getEquippedInventory().getItemBySlot(-BodyPart.Hat.getVal()));
        assertEquals(charm + (long) HAT_CHARM * CHARM_MULTIPLIER, chr.getStat(Stat.charmEXP));
        assertTrue(chr.getAvatarData().getAvatarLook().getHairEquips().contains(HAT));
    }

    // ------------------------------------------------------------------------------------- fixtures

    private static Char player(WorldId world) {
        Char chr = WorldTestUtil.player(WorldType.Normal, world);
        chr.setUser(new User());
        chr.setSkills(new HashSet<>());
        chr.setPotentials(new HashSet<>());
        chr.getFamiliarCodexManager().setFamiliars(new HashSet<>());
        chr.getAvatarData().setAvatarLook(new AvatarLook(true));
        chr.getAccount().setUnion(new Union());
        Client client = new Client(null, new byte[4], new byte[4]) {
            @Override public World getWorld() { return chr.getWorld(); }
            @Override public void write(Packet packet) {}
        };
        client.setWorldId((byte) world.getVal());
        client.setChr(chr);
        chr.setClient(client);
        return chr;
    }

    private static Familiar familiar(Char chr) {
        Familiar familiar = new Familiar(100100, "test", chr, 0);
        familiar.setId(FAMILIAR_ID);
        familiar.setLevel(GameConstants.MAX_FAMILIAR_LEVEL_C_R_E);
        familiar.setGradeExp(familiar.getReqGradeExp());
        familiar.setOptions(new int[]{10001, 10002});
        chr.addFamiliar(familiar);
        return familiar;
    }

    private static void upgrade(Char chr) {
        FamiliarHandlerModule.handleFamiliarUpgrade(chr, FAMILIAR_ID, new InPacket());
    }

    private static List<Object> familiarState(Familiar familiar) {
        return List.of(familiar.getGrade(), familiar.getLevel(), familiar.getLvExp(), familiar.getGradeExp(),
                Arrays.toString(familiar.getOptions()));
    }

    private static void innerAbility(Char chr) {
        chr.setHonorExp(HONOR);
        for (byte key = 1; key <= 3; key++) {
            chr.getPotentials().add(new CharacterPotential(0, key, GameConstants.CHAR_POT_BASE_ID + key, 5,
                    (byte) 0));
        }
    }

    private static Set<String> lines(Char chr) {
        Set<String> lines = new TreeSet<>();
        for (CharacterPotential cp : chr.getPotentials()) {
            lines.add(cp.getPreset() + ":" + cp.getKey() + ":" + cp.getSkillID() + ":" + cp.getSlv() + ":"
                    + cp.getGrade());
        }
        return lines;
    }

    private static Equip carriedHat(Char chr) {
        Equip hat = ItemData.getEquipDeepCopy(HAT, false);
        hat.setId(800);
        hat.setBagIndex(1);
        hat.setInvType(InvType.EQUIP);
        hat.setDateExpire(FileTime.fromType(FileTime.Type.MAX_TIME));
        hat.setInventory(chr.getEquipInventory());
        chr.getEquipInventory().getItems().add(hat);
        return hat;
    }

    private static List<Object> equipState(Char chr, Equip hat) {
        return List.of(chr.getEquipInventory().getItems().toString(), chr.getEquippedInventory().getItems().toString(),
                hat.getBagIndex(), hat.getInvType(), hat.getInventory() == chr.getEquipInventory(),
                new ArrayList<>(chr.getAvatarData().getAvatarLook().getHairEquips()),
                new ArrayList<>(chr.getAvatarData().getAvatarLook().getUnseenEquips()),
                chr.getStat(Stat.charmEXP), hat.getAttribute());
    }

    private static Field familiarOptions() throws NoSuchFieldException {
        Field field = FamiliarOptionData.class.getDeclaredField("options");
        field.setAccessible(true);
        return field;
    }
}
