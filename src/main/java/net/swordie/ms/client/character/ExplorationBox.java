package net.swordie.ms.client.character;

import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.modules.InventoryModule;
import net.swordie.ms.connection.packet.Effect;
import net.swordie.ms.connection.packet.UserPacket;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.util.container.Tuple;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Monster Collection Exploration Boxes on a normal world, as GMS opens them: mesos, the tier's Reward Pouch, a
 * trait-boosting Premium item and the box's item (its String.wz description), shown in one item effect with the box
 * taken. GMS 271, six opens: Trifling 40,000 mesos + 1 Premium + Spell Trace x30 or a Mystical Cube; Adequate 150,000
 * + 3 + Spell Trace x50; Decent 250,000 + 5 + Spell Trace x90. Picks are equal weights (GMS odds unknown); the Decent
 * box's Epic Potential Scroll and all of the Substantial box are inferred from the descriptions and the step pattern.
 */
public final class ExplorationBox {

    public static final int TRIFLING = 2434929;
    static final int ADEQUATE = 2434930;
    static final int DECENT = 2434931;
    public static final int SUBSTANTIAL = 2434932;
    static final int TRIFLING_POUCH = 2434933;
    static final int ADEQUATE_POUCH = 2434934;
    static final int DECENT_POUCH = 2434935;
    static final int SUBSTANTIAL_POUCH = 2434936;
    static final int SPELL_TRACE = 4000999;
    static final int MYSTICAL_CUBE = 2710033;
    static final int EPIC_POTENTIAL_SCROLL = 2049705;
    static final int BONUS_POTENTIAL_SCROLL = 2048308;
    /** inferred: the Spell Trace step past Decent's 90 */
    static final int SUBSTANTIAL_SPELL_TRACES = 150;
    /** Premium Hair Wax .. Premium Cologne */
    static final int FIRST_PREMIUM = 2024112;
    static final int LAST_PREMIUM = 2024117;
    static final String NO_ROOM = "Please make room in your inventory first.";
    static final String NO_MESOS = "You can't hold any more mesos.";
    static final String CANT_OPEN = "This box can't be opened right now.";

    record Tier(int pouch, long mesos, int premiums, List<Tuple<Integer, Integer>> picks) {
    }

    static final Map<Integer, Tier> TIERS = Map.of(
            TRIFLING, new Tier(TRIFLING_POUCH, 40_000, 1,
                    List.of(new Tuple<>(SPELL_TRACE, 30), new Tuple<>(MYSTICAL_CUBE, 1))),
            ADEQUATE, new Tier(ADEQUATE_POUCH, 150_000, 3, List.of(new Tuple<>(SPELL_TRACE, 50))),
            DECENT, new Tier(DECENT_POUCH, 250_000, 5,
                    List.of(new Tuple<>(SPELL_TRACE, 90), new Tuple<>(EPIC_POTENTIAL_SCROLL, 1))),
            SUBSTANTIAL, new Tier(SUBSTANTIAL_POUCH, 400_000, 7, List.of(new Tuple<>(SPELL_TRACE, SUBSTANTIAL_SPELL_TRACES),
                    new Tuple<>(EPIC_POTENTIAL_SCROLL, 1), new Tuple<>(BONUS_POTENTIAL_SCROLL, 1))));

    private ExplorationBox() {
    }

    /** @return the box of an exploration reward tier (0 Trifling .. 3 Substantial; out of range is clamped) */
    public static int forTier(int tier) {
        return TRIFLING + Math.max(0, Math.min(SUBSTANTIAL - TRIFLING, tier));
    }

    public static boolean handles(int itemId) {
        return TIERS.containsKey(itemId);
    }

    /** @return what the box gives, in GMS's effect order: the pick, the Premium item, the pouch */
    static List<Tuple<Integer, Integer>> roll(int box, int pickRoll, int premiumRoll) {
        Tier tier = TIERS.get(box);
        Tuple<Integer, Integer> pick = tier.picks().get(Math.floorMod(pickRoll, tier.picks().size()));
        int premium = FIRST_PREMIUM + Math.floorMod(premiumRoll, LAST_PREMIUM - FIRST_PREMIUM + 1);
        return List.of(new Tuple<>(pick.getLeft(), pick.getRight()), new Tuple<>(premium, tier.premiums()),
                new Tuple<>(tier.pouch(), 1));
    }

    /** @return null when opened, otherwise why not */
    public static String open(Char chr, Item box) {
        Tier tier = box == null ? null : TIERS.get(box.getItemId());
        if (tier == null || box.getQuantity() <= 0) {
            return CANT_OPEN;
        }
        ThreadLocalRandom random = ThreadLocalRandom.current();
        List<Tuple<Integer, Integer>> gains = roll(box.getItemId(), random.nextInt(Short.MAX_VALUE),
                random.nextInt(Short.MAX_VALUE));
        List<Item> items = new ArrayList<>();
        for (Tuple<Integer, Integer> gain : gains) {
            Item item = ItemData.getItemDeepCopy(gain.getLeft());
            if (item == null) {
                return CANT_OPEN;
            }
            item.setQuantity(gain.getRight());
            items.add(item);
        }
        if (!chr.canAddMoney(tier.mesos())) {
            return NO_MESOS;
        }
        if (!chr.canHold(new ArrayList<>(items))) {
            return NO_ROOM;
        }
        int boxId = box.getItemId();
        chr.consumeItem(box, 1);
        InventoryModule.addItems(chr, items, false);
        chr.addMoney(tier.mesos());
        chr.write(WvsContext.message(MessagePacket.incMoneyMessage(tier.mesos())));
        List<Tuple<Integer, Integer>> shown = new ArrayList<>(gains);
        shown.add(new Tuple<>(boxId, -1));
        chr.write(UserPacket.effect(Effect.gainQuestItem(shown)));
        return null;
    }
}
