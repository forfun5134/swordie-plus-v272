package net.swordie.ms.handlers.item;

import net.swordie.ms.client.character.ZeroWeaponModule;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.ProgressionLog;
import net.swordie.ms.client.character.items.Equip;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.items.ItemOption;
import net.swordie.ms.client.character.items.ItemRestrictions;
import net.swordie.ms.client.character.items.UnicubeRoll;
import net.swordie.ms.client.character.items.VioletCubeChoice;
import net.swordie.ms.connection.packet.PotentialRpc;
import net.swordie.ms.connection.packet.potential.PotentialRpcResult;
import net.swordie.ms.connection.packet.potential.PotentialRpcResultCode;
import net.swordie.ms.connection.packet.UserLocal;
import net.swordie.ms.constants.FeatureValues;
import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.enums.ChatType;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.enums.ItemGrade;
import net.swordie.ms.util.Util;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Cubes that roll lines their own way: Cube of Equality (every line at the item's rank), Unicube and Bonus Unicube
 * (one random line rerolled at its own rank) and Violet Cube (twice the item's lines rolled, the player keeps as many
 * as the item has).
 */
public final class PotentialCubes {
    private static final Logger log = LogManager.getLogger();

    public static final int EQUALITY_CUBE = 5062021;
    public static final int UNICUBE = 5062026;
    public static final int BONUS_UNICUBE = 5062523;
    public static final int BONUS_MYSTICAL_CUBE = 2730000;

    /** The cubes the odds page lists, in shop order. */
    private static final int[] ODDS_CUBES = {ItemConstants.GLOWING_CUBE, ItemConstants.BRIGHT_CUBE, EQUALITY_CUBE,
            ItemConstants.VIOLET_CUBE, UNICUBE, ItemConstants.CRAFTSMAN_CUBE, ItemConstants.MEISTER_CUBE,
            ItemConstants.OCCULT_CUBE, ItemConstants.BONUS_GLOWING_CUBE, ItemConstants.BONUS_BRIGHT_CUBE, BONUS_UNICUBE,
            BONUS_MYSTICAL_CUBE};

    /** The cube whose rank-up odds the Violet Cube uses (GMS lists the same odds for them). */
    private static final int VIOLET_RANK_UP_AS = ItemConstants.BLACK_CUBE;

    /** Where cubes are kept: Cash cubes and the Use-tab ones. */
    private static final InvType[] CUBE_INVENTORIES = {InvType.CASH, InvType.CONSUME};

    /** The Unicube window numbers the bonus potential's lines after the potential's (3-5). */
    private static final int BONUS_LINE_OFFSET = 3;

    private PotentialCubes() {
    }

    // ------------------------------------------------------------------------------------------------ Equality

    /**
     * A copy of the equip with every line at the item's own rank; the rank never goes up.
     *
     * @param settings the game settings of the item's world
     */
    static Equip rollEquality(Equip equip, FeatureValues settings) {
        Equip result = equip.deepCopy();
        short hidden = ItemGrade.getHiddenGradeByVal(equip.getBaseGrade()).getVal();
        result.setHiddenOptionBase(hidden, ItemConstants.getCubeThirdLineChance());
        for (int i = 0; i < 3; i++) {
            if (result.getOptionBase(i) < 0) {
                // line 0 is always of the item's rank
                result.setOptionBase(i, Util.getRandomFromCollection(
                        ItemConstants.getWeightedOptionsByEquip(result, false, 0, EQUALITY_CUBE, settings)));
            }
        }
        return result;
    }

    // ------------------------------------------------------------------------------------------------ calls

    /** An Enhance window Unicube, Bonus Unicube or Violet Cube call. */
    public static void onRpc(Char chr, CubeRpcRequest req) {
        PotentialRpcResult reply;
        try {
            reply = switch (req.kind()) {
                case UniCubeUse, BonusUniCubeUse -> useUnicube(chr, req.callId(),
                        req.kind() == CubeRpcRequest.Kind.BonusUniCubeUse, req.cubeSlot(), req.equipPos());
                case UniCubeConfirm, BonusUniCubeConfirm -> PotentialRpcResult.uniCubeConfirm(req.callId(),
                        confirmUnicube(chr, req.keep()));
                case VioletCubeUse -> useViolet(chr, req.callId(), req.cubeSlot(), req.equipPos());
                case VioletCubePick -> PotentialRpcResult.violetCubePick(req.callId(), pickViolet(chr, req.picks()));
                default -> PotentialRpcResult.uniCubeConfirm(req.callId(), PotentialRpcResultCode.Failed);
            };
        } catch (RuntimeException e) {
            log.error(String.format("Cube call %08X failed for character %d", req.method(), chr.getId()), e);
            reply = PotentialRpcResult.uniCubeConfirm(req.callId(), PotentialRpcResultCode.Failed);
        }
        chr.write(PotentialRpc.result(reply));
        chr.dispose();
    }

    private static Equip equipAt(Char chr, int ePos) {
        Item item = chr.getInventoryByType(ePos < 0 ? InvType.EQUIPPED : InvType.EQUIP).getItemBySlot((short) ePos);
        return item instanceof Equip e ? e : null;
    }

    private static Item cubeAt(Char chr, int slot, int cubeId) {
        for (InvType inv : CUBE_INVENTORIES) {
            Item item = chr.getInventoryByType(inv).getItemBySlot((short) slot);
            if (item != null && item.getItemId() == cubeId) {
                return item;
            }
        }
        return null;
    }

    private static Item anyCube(Char chr, int cubeId) {
        for (InvType inv : CUBE_INVENTORIES) {
            Item item = chr.getInventoryByType(inv).getItemByItemID(cubeId);
            if (item != null) {
                return item;
            }
        }
        return null;
    }

    /** The cube fee (same as the other cubes); false when the player can't pay it. */
    private static boolean payFee(Char chr, Equip equip) {
        long fee = ItemHandlerModule.cubeMesoFee(chr, equip);
        if (fee <= 0) {
            return true;
        }
        if (chr.getMoney() < fee) {
            chr.chatMessage(ChatType.SystemNotice, String.format("You need %,d mesos to use a cube on this item.", fee));
            return false;
        }
        chr.deductMoney(fee, ProgressionLog.Sink.CUBES);
        return true;
    }

    private static boolean cubeable(Equip equip, boolean bonus) {
        int grade = bonus ? equip.getBonusGrade() : equip.getBaseGrade();
        var info = equip.getInfo();
        return grade >= ItemGrade.Rare.getVal() && grade <= ItemGrade.Legendary.getVal()
                && (info == null || !info.isFixedPotential())
                && !ItemRestrictions.refuses(equip, ItemRestrictions.Operation.ENHANCE);
    }

    // ------------------------------------------------------------------------------------------------ Unicube

    /**
     * The Unicube's roll: one random line set anew. The reply's value is that line, which opens the client's Unicube
     * window; the player then keeps or reverts it ({@link #confirmUnicube}).
     *
     * @param cubeSlot the cube's slot; when it no longer holds that cube (or isn't sent), any of the cubes is used
     */
    private static PotentialRpcResult useUnicube(Char chr, int callId, boolean bonus, int cubeSlot, int ePos) {
        int cubeId = bonus ? BONUS_UNICUBE : UNICUBE;
        Item cube = cubeAt(chr, cubeSlot, cubeId);
        if (cube == null) {
            cube = anyCube(chr, cubeId);
        }
        Equip equip = equipAt(chr, ePos);
        if (cube == null || equip == null || !cubeable(equip, bonus)) {
            chr.chatMessage(ChatType.SystemNotice, "This cube can't be used on that item.");
            return PotentialRpcResult.uniCube(callId, PotentialRpcResultCode.Failed, 0);
        }
        if (!payFee(chr, equip)) {
            return PotentialRpcResult.uniCube(callId, PotentialRpcResultCode.Failed, 0);
        }
        int[] before = {equip.getOption(0, bonus), equip.getOption(1, bonus), equip.getOption(2, bonus)};
        int line = rerollOneLine(equip, bonus);
        if (line < 0) {
            return PotentialRpcResult.uniCube(callId, PotentialRpcResultCode.Failed, 0);
        }
        chr.setUnicubeRoll(new UnicubeRoll(equip, bonus, line, before[line], equip.getOption(line, bonus)));
        chr.consumeItem(cube, 1);
        applyToChar(chr, equip);
        chr.write(UserLocal.cubeResultNotice(cubeId, equip.getItemId()));
        return PotentialRpcResult.uniCube(callId, PotentialRpcResultCode.Ok, bonus ? line + BONUS_LINE_OFFSET : line);
    }

    /** The Unicube window's keep / revert: keep leaves the new line, otherwise the old one goes back. */
    private static PotentialRpcResultCode confirmUnicube(Char chr, boolean keep) {
        UnicubeRoll roll = chr.getUnicubeRoll();
        chr.setUnicubeRoll(null);
        if (roll != null && !keep && roll.equip().getOption(roll.line(), roll.bonus()) == roll.rolled()) {
            roll.equip().setOption(roll.line(), roll.old(), roll.bonus());
            applyToChar(chr, roll.equip());
        }
        return PotentialRpcResultCode.Ok;
    }

    /** Rerolls one random line at the rank it has. @return the line, or -1 when the item has none */
    static int rerollOneLine(Equip equip, boolean bonus) {
        List<Integer> lines = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            if (equip.getOption(i, bonus) > 0) {
                lines.add(i);
            }
        }
        if (lines.isEmpty()) {
            return -1;
        }
        int line = Util.getRandomFromCollection(lines);
        ItemGrade tier = ItemGrade.getGradeByOption(equip.getOption(line, bonus));
        int option = weightedOption(equip, bonus, tier);
        if (option <= 0) {
            return -1;
        }
        equip.setOption(line, option, bonus);
        return line;
    }

    private static int weightedOption(Equip equip, boolean bonus, ItemGrade tier) {
        List<ItemOption> options = ItemConstants.getOptionsByEquip(equip, bonus, tier);
        int total = 0;
        for (ItemOption io : options) {
            total += Math.max(0, io.getWeight());
        }
        if (total <= 0) {
            return 0;
        }
        int roll = Util.getRandom(total - 1);
        for (ItemOption io : options) {
            roll -= Math.max(0, io.getWeight());
            if (roll < 0) {
                return io.getId();
            }
        }
        return 0;
    }

    // ------------------------------------------------------------------------------------------------ Violet

    /**
     * The Violet Cube's roll. The reply carries the lines to pick from and how many to pick: the client sends the pick
     * ({@link #pickViolet}) once that many are checked. A roll not picked yet is shown again for the same item instead
     * of using another cube.
     */
    private static PotentialRpcResult useViolet(Char chr, int callId, int slot, int ePos) {
        Equip equip = equipAt(chr, ePos);
        VioletCubeChoice waiting = chr.getVioletCubeChoice();
        if (waiting != null && waiting.equip() == equip) {
            return violetReply(callId, waiting);
        }
        Item cube = cubeAt(chr, slot, ItemConstants.VIOLET_CUBE);
        if (cube == null || equip == null || !cubeable(equip, false)) {
            chr.chatMessage(ChatType.SystemNotice, "This cube can't be used on that item.");
            return PotentialRpcResult.violetCube(callId, PotentialRpcResultCode.Failed, 0, null);
        }
        FeatureValues settings = ServerFeatures.forCharacter(chr);
        if (!payFee(chr, equip)) {
            return PotentialRpcResult.violetCube(callId, PotentialRpcResultCode.Failed, 0, null);
        }
        VioletCubeChoice choice = rollViolet(equip, settings);
        chr.setVioletCubeChoice(choice);
        chr.consumeItem(cube, 1);
        chr.write(UserLocal.cubeResultNotice(ItemConstants.VIOLET_CUBE, equip.getItemId()));
        log.info(String.format("Violet Cube: character %d rolled %s for item %d", chr.getId(), choice.options(),
                equip.getItemId()));
        return violetReply(callId, choice);
    }

    private static PotentialRpcResult violetReply(int callId, VioletCubeChoice choice) {
        return PotentialRpcResult.violetCube(callId, PotentialRpcResultCode.Ok, choice.lines(), choice.options());
    }

    /**
     * Twice the item's line count of lines at the (maybe raised) rank, each slot rolled like that line.
     *
     * @param settings the game settings of the item's world
     */
    static VioletCubeChoice rollViolet(Equip equip, FeatureValues settings) {
        int lines = equip.getOptionBase(2) != 0 ? 3 : 2;
        short hidden = ItemGrade.getHiddenGradeByVal(equip.getBaseGrade()).getVal();
        if (hidden >= ItemGrade.HiddenRare.getVal() && hidden < ItemGrade.HiddenLegendary.getVal()
                && Util.succeedProp(ItemConstants.getTierUpChance(VIOLET_RANK_UP_AS, hidden, settings), 1_000_000)) {
            hidden++;
        }
        Equip probe = equip.deepCopy();
        probe.setHiddenOptionBase(hidden, 0);
        ItemGrade grade = ItemGrade.getGradeByVal(probe.getBaseGrade());
        List<Integer> options = new ArrayList<>();
        for (int i = 0; i < lines * 2; i++) {
            ItemGrade tier = ItemConstants.getLineTier(i % lines, gradeOf(hidden), VIOLET_RANK_UP_AS, false, settings);
            int option = weightedOption(probe, false, tier == null ? grade : tier);
            options.add(option);
        }
        return new VioletCubeChoice(equip, hidden, lines, List.copyOf(options));
    }

    /** The shown rank of a hidden one (HiddenEpic -> Epic). */
    private static ItemGrade gradeOf(short hidden) {
        return ItemGrade.getGradeByVal(ItemGrade.Rare.getVal() + hidden - ItemGrade.HiddenRare.getVal());
    }

    /**
     * The player's Violet Cube pick: the option ids from the roll's reply (not their places in it), in the list's
     * order. Each is matched to a rolled line not matched yet (two rolled lines can be the same option).
     */
    private static PotentialRpcResultCode pickViolet(Char chr, List<Integer> pickedOptions) {
        VioletCubeChoice choice = chr.getVioletCubeChoice();
        String why;
        if (choice == null) {
            why = "There are no Violet Cube lines to pick from.";
        } else {
            List<Integer> picks = matchPicks(choice, pickedOptions);
            why = picks == null ? "Pick " + choice.lines() + " of the lines shown." : applyViolet(chr, choice, picks);
        }
        log.info(String.format("Violet Cube pick from character %d: %s (%s)", chr.getId(), pickedOptions,
                why == null ? "done" : why));
        if (why != null) {
            chr.chatMessage(ChatType.SystemNotice, why);
            return PotentialRpcResultCode.Failed;
        }
        return PotentialRpcResultCode.Ok;
    }

    /** @return the rolled lines' places for these option ids, or null when one isn't among the rolled lines */
    static List<Integer> matchPicks(VioletCubeChoice choice, List<Integer> pickedOptions) {
        List<Integer> picks = new ArrayList<>();
        boolean[] taken = new boolean[choice.options().size()];
        for (int option : pickedOptions) {
            int at = -1;
            for (int i = 0; i < taken.length && at < 0; i++) {
                if (!taken[i] && choice.options().get(i) == option) {
                    at = i;
                }
            }
            if (at < 0) {
                return null;
            }
            taken[at] = true;
            picks.add(at);
        }
        return picks;
    }

    /** Puts the picked lines on the item, in the order picked. @return why not, or null when done */
    static String applyViolet(Char chr, VioletCubeChoice choice, List<Integer> picks) {
        Set<Integer> seen = new HashSet<>(picks);
        if (picks.size() != choice.lines() || seen.size() != picks.size()) {
            return "Pick " + choice.lines() + " different lines.";
        }
        for (int p : picks) {
            if (p < 0 || p >= choice.options().size()) {
                return "Pick " + choice.lines() + " different lines.";
            }
        }
        // the first line keeps the item's rank: a pick of that rank goes first
        List<Integer> order = new ArrayList<>(picks);
        ItemGrade rank = gradeOf(choice.hiddenGrade());
        int prime = -1;
        for (int i = 0; i < order.size() && prime < 0; i++) {
            if (ItemGrade.getGradeByOption(choice.options().get(order.get(i))) == rank) {
                prime = i;
            }
        }
        if (prime < 0) {
            return "Pick at least one line of the item's rank.";
        }
        order.add(0, order.remove(prime));
        Equip equip = choice.equip();
        boolean stillThere = chr.getEquippedInventory().getItems().contains(equip)
                || chr.getEquipInventory().getItems().contains(equip);
        if (chr.getVioletCubeChoice() == choice) {
            chr.setVioletCubeChoice(null);
        }
        if (!stillThere) {
            return "The item is no longer in your inventory.";
        }
        for (int i = 0; i < 3; i++) {
            equip.setOptionBase(i, i < order.size() ? choice.options().get(order.get(i)) : 0);
        }
        applyToChar(chr, equip);
        return null;
    }

    // ------------------------------------------------------------------------------------------------ odds

    /**
     * The odds page (@menu > Gear): each cube's rank-up odds and how often its 2nd and 3rd lines are of the rank, in
     * the character's world.
     */
    public static String oddsText(Char chr) {
        FeatureValues settings = ServerFeatures.forCharacter(chr);
        StringBuilder sb = new StringBuilder("#e#bCube odds#k#n (with this server's event rates)\r\n");
        for (int cubeId : ODDS_CUBES) {
            sb.append("\r\n#v").append(cubeId).append("# #b#t").append(cubeId).append("##k\r\n");
            if (cubeId == UNICUBE || cubeId == BONUS_UNICUBE) {
                sb.append("One random line is set anew at the rank it has. No rank up.\r\n");
                continue;
            }
            if (cubeId == EQUALITY_CUBE) {
                sb.append("Every line is of the item's rank. No rank up.\r\n");
                continue;
            }
            int asCube = cubeId == ItemConstants.VIOLET_CUBE ? VIOLET_RANK_UP_AS : cubeId;
            String[] steps = {"Rare > Epic", "Epic > Unique", "Unique > Legendary"};
            List<String> ranks = new ArrayList<>();
            for (int g = ItemGrade.HiddenRare.getVal(); g < ItemGrade.HiddenLegendary.getVal(); g++) {
                int chance = ItemConstants.getTierUpChance(asCube, g, settings);
                if (chance > 0) {
                    ranks.add(steps[g - ItemGrade.HiddenRare.getVal()] + " " + percent(chance));
                }
            }
            sb.append("Rank up: ").append(ranks.isEmpty() ? "none" : String.join(", ", ranks)).append("\r\n");
            boolean bonus = cubeId == ItemConstants.BONUS_GLOWING_CUBE || cubeId == ItemConstants.BONUS_BRIGHT_CUBE
                    || cubeId == BONUS_MYSTICAL_CUBE;
            int legendary = ItemGrade.Legendary.getVal();
            sb.append("Line of the item's rank (Legendary): 2nd ")
                    .append(percent(ItemConstants.getPrimeLineChance(asCube, bonus, 1, legendary, settings)))
                    .append(", 3rd ")
                    .append(percent(ItemConstants.getPrimeLineChance(asCube, bonus, 2, legendary, settings)))
                    .append("\r\n");
            if (cubeId == ItemConstants.VIOLET_CUBE) {
                sb.append("Shows twice the item's lines; you keep as many as it has.\r\n");
            }
        }
        return sb.toString();
    }

    /** A per-million chance as a percent. */
    private static String percent(int perMillion) {
        return String.format("%.2f%%", perMillion / 10_000.0);
    }

    // ------------------------------------------------------------------------------------------------ shared

    /** Shows the changed lines, on Zero's other weapon too. */
    private static void applyToChar(Char chr, Equip equip) {
        if (JobConstants.isZero(chr.getJob()) && ItemConstants.isLongOrBigSword(equip.getItemId())
                && chr.getEquippedInventory().getItems().contains(equip)) {
            int otherPos = ZeroWeaponModule.otherWeaponSlot(equip.getBagIndex());
            if (chr.getEquippedInventory().getItemBySlot(otherPos) instanceof Equip other) {
                other.setOptions(new ArrayList<>(equip.getOptions()));
                other.updateToChar(chr);
            }
        }
        equip.updateToChar(chr);
        if (chr.getEquippedInventory().getItems().contains(equip)) {
            chr.getEquippedInventory().recalcBaseStats(chr);
            chr.initBaseStats();
        }
    }
}
