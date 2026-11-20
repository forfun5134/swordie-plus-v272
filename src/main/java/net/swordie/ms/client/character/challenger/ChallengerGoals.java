package net.swordie.ms.client.character.challenger;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.hexa.HexaModule;
import net.swordie.ms.client.character.items.Equip;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.skills.vmatrix.BoostNodeModule;
import net.swordie.ms.client.character.skills.vmatrix.MatrixRecord;
import net.swordie.ms.constants.HexaConstants;
import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.enums.CharPotGrade;
import net.swordie.ms.enums.ItemGrade;
import net.swordie.ms.world.HeroicRules;

import java.util.Set;
import java.util.function.IntPredicate;
import java.util.function.Predicate;

/**
 * The seasonal Challenger missions' conditions (challenger-missions.tsv kind seasonal: key and amount), read from the
 * character as it is now: Combat Power, its worn symbols, V Matrix and HEXA nodes, Inner Ability and gear potential.
 */
final class ChallengerGoals {

    /** The conditions read here; the others (a specific Legendary ability line, Genesis Awakening) wait for their systems. */
    static final Set<String> TRACKED = Set.of("combat_power", "arcane_total", "sacred_total", "job_nodes_30",
            "boost_nodes_60", "hexa_stat", "hexa_fragments", "ability_unique", "ability_legendary", "emblem_legendary",
            "secondary_legendary", "emblem_bonus_unique", "secondary_bonus_unique");
    static final int SKILL_NODE_LEVEL = 30;
    static final int BOOST_NODE_LEVEL = 60;
    private static final int SKILL_NODE_ICONS = 10000000;
    private static final int BOOST_NODE_ICONS = 20000000;

    private ChallengerGoals() {
    }

    /** @return whether the character meets the condition; false for one this server does not track */
    static boolean reached(Char chr, String key, String amount) {
        return switch (key) {
            case "combat_power" -> chr.getCombatPower() >= Long.parseLong(amount);
            case "arcane_total" -> symbolLevels(chr, ItemConstants::isArcaneSymbol) >= Integer.parseInt(amount);
            case "sacred_total" -> symbolLevels(chr, ItemConstants::isAuthenticForceSymbol) >= Integer.parseInt(amount);
            case "job_nodes_30" -> matrixNodes(chr, false, SKILL_NODE_LEVEL) >= Integer.parseInt(amount);
            case "boost_nodes_60" -> matrixNodes(chr, true, BOOST_NODE_LEVEL) >= Integer.parseInt(amount);
            case "hexa_stat" -> chr.getHexaStats().stream()
                    .anyMatch(s -> s.getCoreId() == HexaConstants.STAT_CORE_UNLOCK[Integer.parseInt(amount) - 1][0]);
            case "hexa_fragments" -> HexaModule.fragmentsSpent(chr) >= Integer.parseInt(amount);
            case "ability_unique" -> chr.getPotentialMan().getGrade() >= CharPotGrade.Unique.ordinal();
            case "ability_legendary" -> chr.getPotentialMan().getGrade() >= CharPotGrade.Legendary.ordinal();
            case "emblem_legendary" -> worn(chr, ItemConstants::isEmblem, e -> e.getBaseGrade() >= ItemGrade.Legendary.getVal());
            case "secondary_legendary" -> worn(chr, ItemConstants::isSecondary,
                    e -> e.getBaseGrade() >= ItemGrade.Legendary.getVal());
            case "emblem_bonus_unique" -> !HeroicRules.type(chr).isHeroic()
                    && worn(chr, ItemConstants::isEmblem, e -> e.getBonusGrade() >= ItemGrade.Unique.getVal());
            case "secondary_bonus_unique" -> !HeroicRules.type(chr).isHeroic()
                    && worn(chr, ItemConstants::isSecondary, e -> e.getBonusGrade() >= ItemGrade.Unique.getVal());
            default -> false;
        };
    }

    /** The current value of a window row's condition (the rate records 600576/600586 hold these). */
    static int value(Char chr, String key) {
        return switch (key) {
            case "abilG" -> chr.getPotentialMan().getGrade();
            case "abil" -> 0; // a specific Legendary line is not tracked here
            case "arc" -> symbolLevels(chr, ItemConstants::isArcaneSymbol);
            case "ath" -> symbolLevels(chr, ItemConstants::isAuthenticForceSymbol);
            case "legEmb" -> worn(chr, ItemConstants::isEmblem, e -> e.getBaseGrade() >= ItemGrade.Legendary.getVal()) ? 1 : 0;
            case "legSub" -> worn(chr, ItemConstants::isSecondary,
                    e -> e.getBaseGrade() >= ItemGrade.Legendary.getVal()) ? 1 : 0;
            case "AddUniqEmb" -> worn(chr, ItemConstants::isEmblem,
                    e -> e.getBonusGrade() >= ItemGrade.Unique.getVal()) ? 1 : 0;
            case "AddUniqSub" -> worn(chr, ItemConstants::isSecondary,
                    e -> e.getBonusGrade() >= ItemGrade.Unique.getVal()) ? 1 : 0;
            case "jobv" -> matrixNodes(chr, false, SKILL_NODE_LEVEL);
            case "enhv" -> matrixNodes(chr, true, BOOST_NODE_LEVEL);
            case "hexStat" -> chr.getHexaStats().stream()
                    .anyMatch(s -> s.getCoreId() == HexaConstants.STAT_CORE_UNLOCK[0][0]) ? 1 : 0;
            case "erda" -> HexaModule.fragmentsSpent(chr);
            case "ap" -> (int) (chr.getCombatPower() / 10_000_000L);
            case "genesis1", "genesis2" -> 0;
            default -> 0;
        };
    }

    private static int symbolLevels(Char chr, IntPredicate kind) {
        int total = 0;
        for (Item item : chr.getEquippedInventory().getItems()) {
            if (item instanceof Equip e && kind.test(e.getItemId())) {
                total += e.getSymbolLevel();
            }
        }
        return total;
    }

    private static int matrixNodes(Char chr, boolean boost, int level) {
        int count = 0;
        for (MatrixRecord mr : chr.getMatrixRecords()) {
            boolean isSkill = mr.getIconID() >= SKILL_NODE_ICONS && mr.getIconID() < BOOST_NODE_ICONS;
            if ((boost ? BoostNodeModule.isBoostNode(mr) : isSkill) && mr.getSlv() >= level) {
                count++;
            }
        }
        return count;
    }

    private static boolean worn(Char chr, IntPredicate kind, Predicate<Equip> grade) {
        for (Item item : chr.getEquippedInventory().getItems()) {
            if (item instanceof Equip e && kind.test(e.getItemId()) && grade.test(e)) {
                return true;
            }
        }
        return false;
    }
}
