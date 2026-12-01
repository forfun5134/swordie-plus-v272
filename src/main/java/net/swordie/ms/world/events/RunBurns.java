package net.swordie.ms.world.events;

import net.swordie.ms.client.character.BurningModule;
import net.swordie.ms.client.character.BurningWindows;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.challenger.ChallengerWorld;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.loaders.BurningEventData;

import java.time.Instant;
import java.util.Optional;

/**
 * A run's leveling burns as v272's world switches meet them. While a run holds Hyper Burning MAX or Burning Beyond in
 * a world and is ACTIVE, the run alone decides that burn there: the world's burning switch and the account's
 * allowance are not consulted, and the burn it gives is v272's own burn on the character ({@link BurningModule}), so
 * one character never has two. Where no run holds the track, the world's switch works as it always did.
 */
public final class RunBurns {

    private static final String HYPER_PREFIX = "hyper.";
    private static final String BEYOND_PREFIX = "beyond.";
    private static final String TERA_PREFIX = "tera_burning.";
    private static final String MIN_LEVEL = "min_level";
    private static final String ZERO_MIN_LEVEL = "zero_min_level";
    private static final String MAX_LEVEL = "max_level";
    private static final String BONUS_LEVELS = "bonus_levels";

    public static final String SKILLS = "burning_skills";
    public static final String BLINK = "hyper_blink";
    public static final String LEVEL_REWARDS = "level_rewards";
    public static final String EXISTING_WINDOW = "existing_window";
    public static final String START_GREETING = "start_greeting";
    public static final String STEP_RECORDS = "step_records";

    private RunBurns() {
    }

    /**
     * @param name one of the run's extras switches ({@link #SKILLS} and the others)
     * @return whether the run has it on; a run saved before the switches existed has v272's (on)
     */
    public static boolean on(BurningEventData profile, Track track, String name) {
        return profile.optionalRule(prefix(track) + name).map(EventSetting.ON::equals).orElse(true);
    }

    public static boolean on(EventContext run, String name) {
        return on(run.profile(), run.track(), name);
    }

    /** @return the run that holds the track in the character's world and is ACTIVE now */
    public static Optional<EventContext> governing(Char chr, Track track, Instant now) {
        return BurningEventService.get().active(chr, track, now);
    }

    /** @return whether a run holds the track in the world and is ACTIVE now */
    public static boolean governs(int worldId, Track track, Instant now) {
        return BurningEventService.get().activeIn(worldId, track, now).isPresent();
    }

    /** @return whether the track is a leveling burn a run writes on the character */
    public static boolean burns(Track track) {
        return track == Track.HYPER_MAX || track == Track.BEYOND || track == Track.TERA_BURNING;
    }

    /**
     * @return the v272 burn type the run writes for the track in that world: a Challenger World's Hyper Burning MAX is
     * its own client type
     */
    public static int type(Track track, int worldId) {
        return switch (track) {
            case HYPER_MAX -> ChallengerWorld.isChallengerWorld(worldId) ? BurningModule.TYPE_HYPER_CHALLENGER
                    : BurningModule.TYPE_HYPER_MAX;
            case BEYOND -> BurningModule.TYPE_BEYOND;
            case TERA_BURNING -> BurningModule.TYPE_TERA;
            case TERA_BLINK, ITEM_BURNING_PLUS, CHALLENGER_PASS, BURNING_EXPRESS, SHINE_PASS ->
                    throw new IllegalArgumentException(track + " gives no burn");
        };
    }

    /** @return the run track a v272 burn type belongs to; empty for none */
    public static Optional<Track> track(int type) {
        if (BurningModule.isHyper(type)) {
            return Optional.of(Track.HYPER_MAX);
        }
        return switch (type) {
            case BurningModule.TYPE_BEYOND -> Optional.of(Track.BEYOND);
            case BurningModule.TYPE_TERA -> Optional.of(Track.TERA_BURNING);
            default -> Optional.empty();
        };
    }

    /** @return the track as players read it */
    public static String title(Track track) {
        return switch (track) {
            case HYPER_MAX -> "Hyper Burning MAX";
            case BEYOND -> "Burning Beyond";
            case TERA_BLINK -> "Tera Blink";
            case ITEM_BURNING_PLUS -> "Item Burning Plus";
            case TERA_BURNING -> "Tera Burning";
            case CHALLENGER_PASS -> "Challenger Pass";
            case BURNING_EXPRESS -> "Burning Express";
            case SHINE_PASS -> "Shine Pass";
        };
    }

    /** @return the level the run's burn of the track stops at */
    public static int cap(BurningEventData profile, Track track) {
        return rule(profile, prefix(track) + MAX_LEVEL);
    }

    /** @return the first level the run's burn of the track adds levels from (Zero's may be later) */
    public static int from(BurningEventData profile, Track track) {
        return rule(profile, prefix(track) + MIN_LEVEL);
    }

    /**
     * @param burnType the v272 burn type the character holds: a Challenger World's Hyper Burning MAX starts at its
     *                 own window's first level when the run's is earlier
     * @return the first level the run's burn of the track adds levels from for this class
     */
    public static int from(BurningEventData profile, Track track, int job, int burnType) {
        int first = rule(profile, prefix(track) + (track == Track.HYPER_MAX && JobConstants.isZero(job)
                ? ZERO_MIN_LEVEL : MIN_LEVEL));
        BurningWindows.Window challenger = BurningWindows.of(BurningWindows.Kind.HYPER_CHALLENGER);
        if (track == Track.HYPER_MAX && burnType == BurningModule.TYPE_HYPER_CHALLENGER && challenger != null) {
            return Math.max(first, challenger.minLevel());
        }
        return first;
    }

    /** @return the levels each level up of the run's burn of the track adds */
    public static int bonus(BurningEventData profile, Track track) {
        return rule(profile, prefix(track) + BONUS_LEVELS);
    }

    /**
     * Extra levels a run's burn gives one natural level up, by the run's own rules: from the track's first level
     * (Zero's for Zero) or the level the character joined at, whichever is higher, up to the track's cap.
     *
     * @param cs      the character's stats, holding the run's burn
     * @param reached the level just reached (before the extra levels)
     */
    public static int extraLevels(CharacterStat cs, BurningEventData profile, Track track, int reached) {
        if (!burns(track) || cs.isBurningEnded() || BurningModule.isExcludedJob(cs.getJob())) {
            return 0;
        }
        String prefix = prefix(track);
        int min = from(profile, track, cs.getJob(), cs.getBurningType());
        int cap = rule(profile, prefix + MAX_LEVEL);
        int prev = reached - 1;
        if (prev < Math.max(min, cs.getBurningStartLevel()) || prev >= cap) {
            return 0;
        }
        int extra = Math.min(rule(profile, prefix + BONUS_LEVELS), cap - reached);
        return Math.max(0, Math.min(extra, GameConstants.MAX_CHAR_LEVEL - reached));
    }

    private static String prefix(Track track) {
        return switch (track) {
            case HYPER_MAX -> HYPER_PREFIX;
            case TERA_BURNING -> TERA_PREFIX;
            default -> BEYOND_PREFIX;
        };
    }

    private static int rule(BurningEventData profile, String key) {
        return Integer.parseInt(profile.rule(key));
    }
}
