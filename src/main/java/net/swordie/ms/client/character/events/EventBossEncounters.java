package net.swordie.ms.client.character.events;

import net.swordie.ms.constants.BossConstants;
import net.swordie.ms.enums.BossCooldown;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * The boss fights Item Burning Plus counts, by the monster whose death ends them: the templates {@link BossCooldown}
 * already treats as the clear, named as the event's tables name them (boss and difficulty). The bosses whose
 * difficulties share one cooldown (Kalos, Kaling, First Adversary, Limbo, Baldrix, Malefic Star, Jupiter) are told
 * apart by their chest, one per difficulty.
 */
public final class EventBossEncounters {

    /** A difficulty as the event's tables write it; Hard and Chaos are the same step of different bosses. */
    public enum Difficulty {
        EASY("Easy", 0),
        NORMAL("Normal", 1),
        HARD("Hard", 2),
        CHAOS("Chaos", 2),
        EXTREME("Extreme", 3);

        private final String label;
        private final int rank;

        Difficulty(String label, int rank) {
            this.label = label;
            this.rank = rank;
        }

        public String label() {
            return label;
        }

        /** @return whether a clear at this difficulty meets an objective at that one (the same or higher) */
        public boolean meets(Difficulty objective) {
            return rank >= objective.rank;
        }

        public static Difficulty named(String label) {
            for (Difficulty d : values()) {
                if (d.label.equalsIgnoreCase(label.trim())) {
                    return d;
                }
            }
            throw new IllegalArgumentException("No boss difficulty " + label);
        }
    }

    /** The event's names of the bosses (the stage and crest tables use them). */
    public static final String ZAKUM = "Zakum";
    public static final String VELLUM = "Vellum";
    public static final String LOTUS = "Lotus";
    public static final String LUCID = "Lucid";
    public static final String WILL = "Will";
    public static final String GLOOM = "Gloom";
    public static final String GUARDIAN_ANGEL_SLIME = "Guardian Angel Slime";
    public static final String DARKNELL = "Darknell";
    public static final String VERUS_HILLA = "Verus Hilla";
    public static final String SEREN = "Chosen Seren";
    public static final String KALOS = "Kalos the Guardian";
    public static final String KALING = "Kaling";
    public static final String FIRST_ADVERSARY = "First Adversary";
    public static final String LIMBO = "Limbo";
    public static final String BALDRIX = "Baldrix";
    public static final String MALEFIC_STAR = "Malefic Star";
    public static final String JUPITER = "Jupiter";

    /** One fight's boss and difficulty. */
    public record Encounter(String boss, Difficulty difficulty) {
        /** @return whether this clear meets an objective naming that boss and difficulty */
        public boolean meets(String objectiveBoss, Difficulty objective) {
            return boss.equalsIgnoreCase(objectiveBoss.trim()) && difficulty.meets(objective);
        }
    }

    private static final Map<Integer, Encounter> BY_TEMPLATE = build();

    private EventBossEncounters() {
    }

    private static Map<Integer, Encounter> build() {
        Map<Integer, Encounter> res = new HashMap<>();
        one(res, ZAKUM, Difficulty.EASY, BossCooldown.ZakumEasy);
        one(res, ZAKUM, Difficulty.NORMAL, BossCooldown.Zakum);
        one(res, ZAKUM, Difficulty.CHAOS, BossCooldown.ZakumHard);
        one(res, VELLUM, Difficulty.NORMAL, BossCooldown.Vellum);
        one(res, VELLUM, Difficulty.CHAOS, BossCooldown.VellumHard);
        one(res, LOTUS, Difficulty.NORMAL, BossCooldown.Lotus);
        one(res, LOTUS, Difficulty.HARD, BossCooldown.LotusHard);
        one(res, LOTUS, Difficulty.EXTREME, BossCooldown.LotusExtreme);
        one(res, LUCID, Difficulty.EASY, BossCooldown.LucidEasy);
        one(res, LUCID, Difficulty.NORMAL, BossCooldown.Lucid);
        one(res, LUCID, Difficulty.HARD, BossCooldown.LucidHard);
        one(res, WILL, Difficulty.EASY, BossCooldown.WillEasy);
        one(res, WILL, Difficulty.NORMAL, BossCooldown.Will);
        one(res, WILL, Difficulty.HARD, BossCooldown.WillHard);
        one(res, GLOOM, Difficulty.NORMAL, BossCooldown.Gloom);
        one(res, GLOOM, Difficulty.CHAOS, BossCooldown.GloomHard);
        one(res, GUARDIAN_ANGEL_SLIME, Difficulty.NORMAL, BossCooldown.GuardianAngelSlime);
        one(res, GUARDIAN_ANGEL_SLIME, Difficulty.CHAOS, BossCooldown.GuardianAngelSlimeChaos);
        one(res, DARKNELL, Difficulty.NORMAL, BossCooldown.Darknell);
        one(res, DARKNELL, Difficulty.HARD, BossCooldown.DarknellHard);
        one(res, VERUS_HILLA, Difficulty.NORMAL, BossCooldown.VerusHilla);
        one(res, VERUS_HILLA, Difficulty.HARD, BossCooldown.VerusHillaHard);
        one(res, SEREN, Difficulty.NORMAL, BossCooldown.Seren);
        one(res, SEREN, Difficulty.HARD, BossCooldown.SerenHard);
        one(res, SEREN, Difficulty.EXTREME, BossCooldown.SerenExtreme);
        modes(res, KALOS, BossConstants.KALOS_MODE_NAMES, BossConstants.KALOS_CHEST);
        modes(res, KALING, BossConstants.KALING_MODE_NAMES, BossConstants.getKalingChests());
        byBase(res, FIRST_ADVERSARY, BossConstants.ADVERSARY_MODE_NAMES, BossConstants.ADVERSARY_BASE,
                BossCooldown.FirstAdversary);
        byBase(res, LIMBO, BossConstants.LIMBO_MODE_NAMES, BossConstants.LIMBO_BASE, BossCooldown.Limbo);
        byBase(res, BALDRIX, BossConstants.BALDRIX_MODE_NAMES, BossConstants.BALDRIX_BASE, BossCooldown.Baldrix);
        byBase(res, MALEFIC_STAR, BossConstants.MALEFIC_MODE_NAMES, BossConstants.MALEFIC_BASE,
                BossCooldown.MaleficStar);
        byBase(res, JUPITER, BossConstants.JUPITER_MODE_NAMES, BossConstants.JUPITER_BASE, BossCooldown.Jupiter);
        return Collections.unmodifiableMap(res);
    }

    private static void one(Map<Integer, Encounter> res, String boss, Difficulty difficulty, BossCooldown clear) {
        for (int template : clear.getTemplateIds()) {
            put(res, template, new Encounter(boss, difficulty));
        }
    }

    private static void modes(Map<Integer, Encounter> res, String boss, String[] names, int[] chests) {
        for (int mode = 0; mode < chests.length; mode++) {
            put(res, chests[mode], new Encounter(boss, Difficulty.named(names[mode])));
        }
    }

    /** A cooldown whose templates are per-difficulty offsets from each difficulty's first monster id. */
    private static void byBase(Map<Integer, Encounter> res, String boss, String[] names, int[] bases,
                               BossCooldown clear) {
        for (int template : clear.getTemplateIds()) {
            int mode = -1;
            for (int i = 0; i < bases.length; i++) {
                if (template >= bases[i] && (mode < 0 || bases[i] > bases[mode])) {
                    mode = i;
                }
            }
            if (mode < 0) {
                throw new IllegalStateException(boss + " clear " + template + " is below every difficulty's base");
            }
            put(res, template, new Encounter(boss, Difficulty.named(names[mode])));
        }
    }

    private static void put(Map<Integer, Encounter> res, int template, Encounter encounter) {
        Encounter before = res.put(template, encounter);
        if (before != null && !before.equals(encounter)) {
            throw new IllegalStateException("Monster " + template + " ends both " + before + " and " + encounter);
        }
    }

    /** @return the fight this monster's death ends, or null when the event doesn't count it */
    public static Encounter of(int templateId) {
        return BY_TEMPLATE.get(templateId);
    }

    /** @return every template the event counts, for the data checks */
    static Map<Integer, Encounter> all() {
        return BY_TEMPLATE;
    }
}
