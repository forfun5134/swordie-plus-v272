package net.swordie.ms.client.character;

import net.swordie.ms.client.character.BurningWindows.Kind;
import net.swordie.ms.client.character.BurningWindows.Window;
import net.swordie.ms.constants.FeatureValues;
import net.swordie.ms.constants.ServerFeatures;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import net.swordie.ms.world.events.EventContext;
import net.swordie.ms.world.events.RunBurns;

import java.util.LinkedHashSet;
import java.util.Optional;
import java.util.Set;

/** The passives a Burning character holds (burning-events.tsv skill; settings burning_skills, hyper_blink). */
public final class BurningSkills {

    private static final Logger log = LogManager.getLogger(BurningSkills.class);

    private BurningSkills() {
    }

    /** @return every skill this system hands out */
    static Set<Integer> all() {
        Set<Integer> ids = new LinkedHashSet<>();
        for (Kind kind : Kind.values()) {
            Window w = BurningWindows.of(kind);
            if (w != null && w.skill() > 0) {
                ids.add(w.skill());
            }
        }
        return ids;
    }

    /** @return the skills the character should hold now */
    static Set<Integer> wanted(CharacterStat cs, FeatureValues settings) {
        return wanted(cs, settings, Optional.empty());
    }

    /** @return the skills the character should hold now: a run's burn follows the run's switches, not the world's */
    static Set<Integer> wanted(Char chr) {
        Optional<EventContext> run = BurningModule.runOfBurn(chr);
        if (run.isEmpty() && BurningModule.runBurnUnconfirmed(chr)) {
            Set<Integer> held = new LinkedHashSet<>();
            for (int id : all()) {
                if (chr.hasSkill(id)) {
                    held.add(id);
                }
            }
            return held;
        }
        if (run.isEmpty() && BurningModule.isRunBurn(chr)) {
            return new LinkedHashSet<>();
        }
        return wanted(chr.getAvatarData().getCharacterStat(), ServerFeatures.forCharacter(chr), run);
    }

    /**
     * @param run the run that holds the character's burn: its switches decide the skills and the world's are not read
     */
    static Set<Integer> wanted(CharacterStat cs, FeatureValues settings, Optional<EventContext> run) {
        Set<Integer> ids = new LinkedHashSet<>();
        Kind kind = BurningModule.activeKind(cs, run);
        if (kind == null) {
            return ids;
        }
        Window w = BurningWindows.of(kind);
        boolean passive = run.isPresent() ? RunBurns.on(run.get(), RunBurns.SKILLS)
                : settings.on(ServerFeatures.Feature.BURNING_SKILLS);
        if (passive && w != null && w.skill() > 0) {
            ids.add(w.skill());
        }
        Window blink = BurningWindows.of(Kind.HYPER_BLINK);
        boolean blinkOn = run.isPresent() ? RunBurns.on(run.get(), RunBurns.BLINK)
                : settings.on(ServerFeatures.Feature.HYPER_BLINK);
        if ((kind == Kind.HYPER || kind == Kind.HYPER_CHALLENGER) && blinkOn && blink != null && blink.skill() > 0
                && cs.getLevel() >= blink.minLevel() && cs.getLevel() < blink.maxLevel()) {
            ids.add(blink.skill());
        }
        return ids;
    }

    /** Gives and takes the skills so the character holds what {@link #wanted} says. */
    public static void sync(Char chr) {
        if (chr == null || chr.getAvatarData() == null || chr.getId() == 0) {
            return;
        }
        try {
            Set<Integer> want = wanted(chr);
            for (int id : all()) {
                boolean has = chr.hasSkill(id);
                if (want.contains(id) && !has) {
                    chr.addSkill(id, 1, 1);
                } else if (!want.contains(id) && has) {
                    chr.removeSkillAndSendPacket(id);
                }
            }
        } catch (Exception e) {
            log.error("Burning: skills of " + chr.getName(), e);
        }
    }
}
