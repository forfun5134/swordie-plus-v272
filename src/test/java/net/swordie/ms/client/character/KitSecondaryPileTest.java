package net.swordie.ms.client.character;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.User;
import net.swordie.ms.client.character.avatar.AvatarLook;
import net.swordie.ms.client.character.avatar.EarStyle;
import net.swordie.ms.client.character.items.BodyPart;
import net.swordie.ms.client.character.items.Equip;
import net.swordie.ms.client.character.items.EquipDropFilter;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.union.Union;
import net.swordie.ms.connection.db.IdAssigner;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.constants.JobConstants.JobEnum;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.handlers.item.InventoryHandler;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.containerclasses.EquipItemInfo;
import net.swordie.ms.loaders.containerclasses.FieldInfo;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.util.Position;
import net.swordie.ms.world.Channel;
import net.swordie.ms.world.World;
import net.swordie.ms.world.WorldType;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.Foothold;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * The class secondary the login and level-up check hands out ({@link JobStarterKit#giveMissingSecondary}) comes once:
 * a character whose job was set without @job keeps its old path's record, and the check used to count the worn or
 * carried secondary as another class's, adding one more at every login and level up. Kit secondaries carry no
 * tradeBlock, notSale or quest flag in Character.wz, so the Equip tab drops them as any other equip.
 */
public class KitSecondaryPileTest {
    private static final int POWERS_MEDALLION = 1352200;
    private static final int WHITE_TIGER_BLADE = 1352800;
    private static final int MECHANIC_PISTOL = 1492000;
    private static final int MAGNUM = 1352700;
    private static final int PIRATE = 16;
    private static final int EARLIER_SECONDARIES_FIRST = 1353000;
    private static final int EARLIER_REBIRTHS = 31;
    private static final int WARRIOR = 1;
    private static final int HERO_LEVEL = 260;
    private static final int HAYATO_KIT_LEVEL = 10;
    private static final int FIGHTER_LEVEL = 30;

    @Rule public StandInDatabase db = new StandInDatabase();

    private final Map<Integer, EquipItemInfo> saved = new HashMap<>();

    @Before public void seed() {
        FeatureOverrides.setWorld(WorldId.Bera.getVal(), Map.of());
        Item.setIdAssigner(new IdAssigner<>(Item.class));
        for (int id : new int[]{POWERS_MEDALLION, WHITE_TIGER_BLADE, MECHANIC_PISTOL, MAGNUM, fighterMedal()}) {
            saved.put(id, ItemData.getEquips().get(id));
            var info = new EquipItemInfo();
            info.setItemId(id);
            info.setrJob((short) (id == MECHANIC_PISTOL || id == MAGNUM ? PIRATE : WARRIOR));
            info.setrLevel((short) HAYATO_KIT_LEVEL);
            info.setOptions(List.of(0, 0, 0, 0, 0, 0, 0));
            ItemData.getEquips().put(id, info);
        }
    }

    private static int fighterMedal() {
        return JobMedals.getMedal(JobPathModule.getJobPath(JobEnum.HERO.getJobId()), 1);
    }

    @After public void restore() {
        FeatureOverrides.clear();
        saved.forEach((id, info) -> {
            if (info == null) {
                ItemData.getEquips().remove(id);
            } else {
                ItemData.getEquips().put(id, info);
            }
        });
    }

    private static Char character(WorldType type, int job, int level, int pathFinalJob) {
        return character(WorldTestUtil.player(type), job, level, pathFinalJob);
    }

    /** A character whose job change sets only the job: the class's own advancement needs the game data. */
    private static Char advancingCharacter(int job, int level, int pathFinalJob) {
        Char template = WorldTestUtil.player(WorldType.Normal);
        Char chr = new Char() {
            @Override public World getWorld() {
                return template.getWorld();
            }

            @Override public int advanceJob(int id) {
                getAvatarData().getCharacterStat().setJob(id);
                return 0;
            }
        };
        chr.setAvatarData(template.getAvatarData());
        chr.setQuestManager(new QuestManager(chr));
        chr.getInventories().forEach(inv -> inv.setChr(chr));
        chr.setId(template.getId());
        chr.setAccount(template.getAccount());
        return character(chr, job, level, pathFinalJob);
    }

    private static Char character(Char chr, int job, int level, int pathFinalJob) {
        var look = new AvatarLook(true);
        look.setEarStyle(EarStyle.Normal);
        chr.getAvatarData().setAvatarLook(look);
        var cs = chr.getAvatarData().getCharacterStat();
        cs.setJob(job);
        cs.setSubJob(0);
        cs.setLevel(level);
        JobPathModule.setActivePath(chr, JobPathModule.getJobPath(pathFinalJob));
        return chr;
    }

    private static Equip carry(Char chr, int itemId) {
        Equip equip = ItemData.getEquipDeepCopy(itemId, false);
        chr.getEquipInventory().addItem(equip);
        return equip;
    }

    private static void wear(Char chr, int itemId) {
        Equip equip = ItemData.getEquipDeepCopy(itemId, false);
        equip.setBagIndex(BodyPart.Shield.getVal());
        chr.getEquippedInventory().addItem(equip);
    }

    private static long owned(Char chr, int itemId) {
        return chr.getInventories().stream().flatMap(inv -> inv.getItems().stream())
                .filter(i -> i.getItemId() == itemId).count();
    }

    /** Char 288 on the v272 server: a Hero with a Bowmaster path record, a worn Powers Medallion and nine more. */
    @Test public void aHeroWithAnotherPathsRecordGetsNoSecondMedallion() {
        Char chr = character(WorldType.Normal, JobEnum.HERO.getJobId(), HERO_LEVEL, JobEnum.BOWMASTER.getJobId());
        wear(chr, POWERS_MEDALLION);

        for (int login = 0; login < 3; login++) {
            JobStarterKit.giveMissingSecondary(chr);
        }

        assertEquals(1, owned(chr, POWERS_MEDALLION));
        assertTrue(EquipDropFilter.isUsableBy(POWERS_MEDALLION, chr));
    }

    /** Char 298: a Hayato with a Hero path record carrying its White Tiger Blade. */
    @Test public void aCarriedSecondaryIsNotGivenAgain() {
        Char chr = character(WorldType.Normal, JobEnum.HAYATO_4.getJobId(), HERO_LEVEL, JobEnum.HERO.getJobId());
        carry(chr, WHITE_TIGER_BLADE);

        JobStarterKit.giveMissingSecondary(chr);

        assertEquals(1, owned(chr, WHITE_TIGER_BLADE));
        assertEquals(0, JobStarterKit.getMissingSecondary(chr));
        assertTrue("A pile from before the record counts as given", JobStarterKit.wasGiven(chr, WHITE_TIGER_BLADE));
    }

    /** GMS gives a secondary once, with the advancement: a sold one doesn't come back at the next login. */
    @Test public void aSoldSecondaryIsNotGivenAgainAtTheNextLogin() {
        Char chr = character(WorldType.Normal, JobEnum.HERO.getJobId(), HERO_LEVEL, JobEnum.HERO.getJobId());
        JobStarterKit.giveMissingSecondary(chr);
        sell(chr, POWERS_MEDALLION);

        JobStarterKit.giveMissingSecondary(chr);
        JobStarterKit.giveMissingSecondary(chr);

        assertEquals(0, owned(chr, POWERS_MEDALLION));
        assertEquals(0, JobStarterKit.getMissingSecondary(chr));
    }

    @Test public void aKitSecondarySoldAfterTheAdvancementIsNotGivenAtLogin() {
        Char chr = character(WorldType.Normal, JobEnum.MECHANIC_4.getJobId(), HAYATO_KIT_LEVEL,
                JobEnum.MECHANIC_4.getJobId());
        chr.setPosition(new Position(0, 0));
        var field = new Field(100000000);
        field.setChannelInstance(new Channel(WorldId.Bera, 1));
        chr.setField(field);
        var union = new Union();
        union.setPresets(3);
        union.setUnionBoards(new ArrayList<>());
        union.setAccount(chr.getAccount());
        chr.getAccount().setUnion(union);
        JobStarterKit.give(chr, JobEnum.MECHANIC_4.getJobId());
        assertEquals(1, owned(chr, MAGNUM));
        sell(chr, MAGNUM);

        JobStarterKit.giveMissingSecondary(chr);

        assertEquals(0, owned(chr, MAGNUM));
    }

    /** Another class's secondary (a new advancement after a rebirth) is still given, once. */
    @Test public void aNewClassesSecondaryIsGivenOnce() {
        Char chr = character(WorldType.Normal, JobEnum.HAYATO_4.getJobId(), HERO_LEVEL, JobEnum.HAYATO_4.getJobId());
        JobStarterKit.giveMissingSecondary(chr);
        assertEquals(1, owned(chr, WHITE_TIGER_BLADE));

        chr.getAvatarData().getCharacterStat().setJob(JobEnum.HERO.getJobId());
        JobPathModule.setActivePath(chr, JobPathModule.getJobPath(JobEnum.HERO.getJobId()));
        JobStarterKit.giveMissingSecondary(chr);
        JobStarterKit.giveMissingSecondary(chr);

        assertEquals(1, owned(chr, POWERS_MEDALLION));
        assertEquals(1, owned(chr, WHITE_TIGER_BLADE));
    }

    /** Many rebirths fill the record: it stays within a quest record, dropping the oldest ids first. */
    @Test public void theRecordStaysWithinAQuestRecordAfterManyRebirths() {
        Char chr = character(WorldType.Normal, JobEnum.HAYATO_4.getJobId(), HERO_LEVEL, JobEnum.HAYATO_4.getJobId());
        List<String> earlier = new java.util.ArrayList<>();
        for (int id = EARLIER_SECONDARIES_FIRST; id < EARLIER_SECONDARIES_FIRST + EARLIER_REBIRTHS; id++) {
            earlier.add(String.valueOf(id));
        }
        chr.getQuestManager().setHiddenRecord(JobStarterKit.SECONDARY_GIVEN_QR, String.join(",", earlier));

        JobStarterKit.giveMissingSecondary(chr);
        chr.getAvatarData().getCharacterStat().setJob(JobEnum.HERO.getJobId());
        JobPathModule.setActivePath(chr, JobPathModule.getJobPath(JobEnum.HERO.getJobId()));
        JobStarterKit.giveMissingSecondary(chr);

        String record = chr.getQuestManager().getHiddenRecord(JobStarterKit.SECONDARY_GIVEN_QR);
        assertTrue(record.length() <= GameConstants.HIDDEN_RECORD_MAX_LENGTH);
        assertTrue(JobStarterKit.wasGiven(chr, WHITE_TIGER_BLADE));
        assertTrue(JobStarterKit.wasGiven(chr, POWERS_MEDALLION));
        assertFalse("The oldest id makes room", JobStarterKit.wasGiven(chr, EARLIER_SECONDARIES_FIRST));
        assertTrue(JobStarterKit.wasGiven(chr, EARLIER_SECONDARIES_FIRST + EARLIER_REBIRTHS - 1));
        assertEquals(1, owned(chr, POWERS_MEDALLION));
    }

    private static void sell(Char chr, int itemId) {
        Item item = chr.getEquipInventory().getItems().stream().filter(i -> i.getItemId() == itemId).findFirst()
                .orElseThrow();
        chr.getEquipInventory().removeItem(item, false);
    }

    @Test public void aClassWithoutItsSecondaryGetsOneOnlyOnce() {
        Char chr = character(WorldType.Normal, JobEnum.HERO.getJobId(), HERO_LEVEL, JobEnum.HERO.getJobId());

        JobStarterKit.giveMissingSecondary(chr);
        JobStarterKit.giveMissingSecondary(chr);

        assertEquals(1, owned(chr, POWERS_MEDALLION));
    }

    /** The level-up that advances a job path gives the new job's secondary itself; the level-up check after it adds none. */
    @Test public void theAdvancingLevelUpGivesTheSecondaryOnce() {
        Char chr = advancingCharacter(JobEnum.WARRIOR.getJobId(), FIGHTER_LEVEL, JobEnum.HERO.getJobId());
        connect(chr);
        assertEquals(0, owned(chr, POWERS_MEDALLION));

        JobPathModule.onLevelUp(chr);

        assertEquals(JobEnum.FIGHTER.getJobId(), chr.getJob());
        assertEquals(1, owned(chr, POWERS_MEDALLION));
        assertTrue(JobStarterKit.wasGiven(chr, POWERS_MEDALLION));

        JobStarterKit.giveMissingSecondary(chr);
        JobPathModule.onLevelUp(chr);

        assertEquals(1, owned(chr, POWERS_MEDALLION));
    }

    @Test public void theFilterJudgesByTheJobWhenThePathIsAnotherClasss() {
        Char chr = character(WorldType.Normal, JobEnum.HERO.getJobId(), HERO_LEVEL, JobEnum.BOWMASTER.getJobId());

        assertTrue(EquipDropFilter.isUsableBy(POWERS_MEDALLION, chr));
        assertTrue(EquipDropFilter.getClassNames(chr).contains("HERO"));
    }

    /** The Heroic world (v272 world 52) drops equips to the ground for their dropper, kit secondaries included. */
    @Test public void aKitSecondaryInTheEquipTabDrops() {
        for (WorldType type : new WorldType[]{WorldType.Reboot, WorldType.Normal}) {
            Char chr = character(type, JobEnum.HERO.getJobId(), HERO_LEVEL, JobEnum.HERO.getJobId());
            connect(chr);
            var field = new FloorField(100000000);
            chr.setField(field);
            chr.setPosition(new Position(0, -10));
            Equip spare = carry(chr, POWERS_MEDALLION);

            InventoryHandler.moveSlot(chr, InvType.EQUIP, (short) spare.getBagIndex(), (short) 0, 1);

            assertNull(chr.getEquipInventory().getItemBySlot(spare.getBagIndex()));
            assertEquals(1, field.getDrops().size());
            assertEquals(POWERS_MEDALLION, field.getDrops().iterator().next().getItem().getItemId());
        }
    }

    private static void connect(Char chr) {
        var client = new Client(null, new byte[4], new byte[4]) {
            @Override public void write(net.swordie.ms.connection.Packet packet) {
            }
        };
        client.setWorldId((byte) chr.getAccount().getWorldId());
        client.setChr(chr);
        chr.setClient(client);
        chr.setUser(new User());
    }

    /** A map with one flat floor at y=0, so the drop path can find where an item lands. */
    private static final class FloorField extends Field {
        private final FieldInfo info;

        FloorField(int id) {
            super(id);
            info = new FieldInfo(id) {
                @Override public Foothold findFootHoldBelow(Position pos) {
                    return new Foothold(1, 0, 0, -500, 0, 500, 0, 0, 0, 0);
                }
            };
        }

        @Override public FieldInfo getInfo() {
            return info;
        }
    }
}
