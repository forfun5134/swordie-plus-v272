package net.swordie.ms.world.field;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterMutation;
import net.swordie.ms.life.npc.Npc;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.NpcData;
import net.swordie.ms.util.Position;
import net.swordie.ms.util.ResetClock;

/** The traveling Temple of Time merchant used by quests 3546 and 3547. */
public final class StrangeOrnateChest {
    private static final int CHEST_NPC = 2140005;
    public static final int SHOP_FIELD = 270_000_200;
    private static final int THREE_DOORS = 270_000_000;

    private record Spot(int fieldId, int x, int y) {}

    // GMS's documented maps, with positions matched to walkable footholds in the v271 data; the daily order is inferred.
    private static final Spot RESTING_SPOT_OF_MEMORY = new Spot(270_010_110, -113, 179);
    private static final Spot RESTING_SPOT_OF_REGRET = new Spot(270_020_210, 90, 180);
    private static final Spot MEMORY_LANE_3 = new Spot(270_010_300, 242, 181);
    private static final Spot RESTING_SPOT_OF_OBLIVION = new Spot(270_030_410, 87, -442);
    private static final Spot FROZEN_PAST = new Spot(270_020_000, -309, 180);
    private static final Spot ROAD_TO_OBLIVION_3 = new Spot(270_030_300, -577, -140);
    private static final Spot MEMORY_LANE_5 = new Spot(270_010_500, 221, 181);
    private static final Spot BURNING_PAST = new Spot(270_030_000, -309, 180);
    private static final Spot ROAD_OF_REGRETS_2 = new Spot(270_020_200, -160, 181);
    private static final Spot ROAD_TO_OBLIVION_4 = new Spot(270_030_400, 628, 181);
    private static final Spot ROAD_OF_REGRETS_3 = new Spot(270_020_300, -169, -542);
    private static final Spot ROAD_TO_OBLIVION_5 = new Spot(270_030_500, -949, -570);

    private static final Spot[] LOCATIONS = {
            RESTING_SPOT_OF_MEMORY, RESTING_SPOT_OF_REGRET, MEMORY_LANE_3,
            RESTING_SPOT_OF_OBLIVION, FROZEN_PAST, ROAD_TO_OBLIVION_3,
            MEMORY_LANE_5, BURNING_PAST, ROAD_OF_REGRETS_2,
            ROAD_TO_OBLIVION_4, ROAD_OF_REGRETS_3, ROAD_TO_OBLIVION_5,
    };

    private static final Spot SHOP = new Spot(SHOP_FIELD, 300, 164);

    private StrangeOrnateChest() {
    }

    private static Spot currentLocation() {
        return LOCATIONS[Math.floorMod(ResetClock.today().toEpochDay(), LOCATIONS.length)];
    }

    public static void refresh(Field field) {
        int id = field.getId();
        if (id != SHOP_FIELD && (id < 270_010_110 || id > 270_030_500)) {
            return;
        }
        Spot spot = id == SHOP_FIELD ? SHOP : currentLocation();
        synchronized (field) {
            var chest = field.getLifeByTemplateId(CHEST_NPC);
            if (spot.fieldId() != id) {
                if (chest != null) {
                    field.removeLife(chest.getObjectId(), false);
                }
            } else if (chest == null) {
                spawn(field, spot);
            }
        }
    }

    private static void spawn(Field field, Spot spot) {
        Npc npc = NpcData.getNpcDeepCopyById(CHEST_NPC);
        var foothold = field.findFootHoldBelow(new Position(spot.x(), spot.y() - 2));
        if (npc == null || foothold == null) {
            return;
        }
        int y = foothold.getYFromX(spot.x());
        npc.setPosition(new Position(spot.x(), y));
        npc.setCy(y);
        npc.setFh(foothold.getId());
        npc.setRx0(spot.x());
        npc.setRx1(spot.x());
        npc.setNotRespawnable(true);
        field.spawnLife(npc, null);
    }

    public static boolean canEnter(Char chr) {
        return chr.getFieldID() == currentLocation().fieldId();
    }

    public static int exitField(Char chr) {
        int origin = chr.getOrnateChestEntrance();
        chr.setOrnateChestEntrance(0);
        for (Spot spot : LOCATIONS) {
            if (spot.fieldId() == origin) {
                return origin;
            }
        }
        return THREE_DOORS;
    }

    public static void buyQuestItem(Char chr, int questId) {
        int itemId = switch (questId) {
            case 3546 -> 4033169; // Quill Pen
            case 3547 -> 4033170; // Ink Pot
            default -> 0;
        };
        if (itemId == 0) {
            return;
        }
        boolean locked = CharacterMutation.lockMutable(chr);
        try {
            if (chr.getFieldID() != SHOP_FIELD || !chr.hasQuestInProgress(questId) || chr.hasItem(itemId)) {
                return;
            }
            if (chr.getMoney() < 1) {
                chr.chatMessage("You need 1 meso.");
                return;
            }
            var item = ItemData.getItemDeepCopy(itemId);
            if (item == null) {
                return;
            }
            if (!chr.canHold(itemId, 1)) {
                chr.chatMessage("Make room in your Etc inventory first.");
                return;
            }
            item.setQuantity(1);
            chr.addItemToInventory(item);
            if (chr.hasItem(itemId)) {
                chr.deductMoney(1);
            }
        } finally {
            CharacterMutation.unlock(locked);
        }
    }
}
