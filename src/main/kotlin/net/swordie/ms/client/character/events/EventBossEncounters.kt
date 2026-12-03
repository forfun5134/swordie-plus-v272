package net.swordie.ms.client.character.events

import net.swordie.ms.constants.BossConstants
import net.swordie.ms.enums.BossCooldown
import java.util.Collections

/**
 * The boss fights Item Burning Plus counts, by the monster whose death ends them: the templates [BossCooldown]
 * already treats as the clear, named as the event's tables name them (boss and difficulty). The bosses whose
 * difficulties share one cooldown (Kalos, Kaling, First Adversary, Limbo, Baldrix, Malefic Star, Jupiter) are told
 * apart by their chest, one per difficulty.
 */
object EventBossEncounters {

    /** A difficulty as the event's tables write it; Hard and Chaos are the same step of different bosses. */
    enum class Difficulty(private val label: String, private val rank: Int) {
        EASY("Easy", 0),
        NORMAL("Normal", 1),
        HARD("Hard", 2),
        CHAOS("Chaos", 2),
        EXTREME("Extreme", 3),
        ;

        fun label(): String = label

        /** @return whether a clear at this difficulty meets an objective at that one (the same or higher) */
        fun meets(objective: Difficulty): Boolean = rank >= objective.rank

        companion object {
            @JvmStatic
            fun named(label: String): Difficulty {
                for (d in entries) {
                    if (d.label.equals(label.trim(), ignoreCase = true)) {
                        return d
                    }
                }
                throw IllegalArgumentException("No boss difficulty $label")
            }
        }
    }

    /** The event's names of the bosses (the stage and crest tables use them). */
    const val ZAKUM: String = "Zakum"
    const val VELLUM: String = "Vellum"
    const val LOTUS: String = "Lotus"
    const val LUCID: String = "Lucid"
    const val WILL: String = "Will"
    const val GLOOM: String = "Gloom"
    const val GUARDIAN_ANGEL_SLIME: String = "Guardian Angel Slime"
    const val DARKNELL: String = "Darknell"
    const val VERUS_HILLA: String = "Verus Hilla"
    const val SEREN: String = "Chosen Seren"
    const val KALOS: String = "Kalos the Guardian"
    const val KALING: String = "Kaling"
    const val FIRST_ADVERSARY: String = "First Adversary"
    const val LIMBO: String = "Limbo"
    const val BALDRIX: String = "Baldrix"
    const val MALEFIC_STAR: String = "Malefic Star"
    const val JUPITER: String = "Jupiter"

    /** One fight's boss and difficulty. */
    @JvmRecord
    data class Encounter(val boss: String, val difficulty: Difficulty) {
        /** @return whether this clear meets an objective naming that boss and difficulty */
        fun meets(objectiveBoss: String, objective: Difficulty): Boolean =
            boss.equals(objectiveBoss.trim(), ignoreCase = true) && difficulty.meets(objective)
    }

    private val BY_TEMPLATE: Map<Int, Encounter> = build()

    private fun build(): Map<Int, Encounter> {
        val res = HashMap<Int, Encounter>()
        one(res, ZAKUM, Difficulty.EASY, BossCooldown.ZakumEasy)
        one(res, ZAKUM, Difficulty.NORMAL, BossCooldown.Zakum)
        one(res, ZAKUM, Difficulty.CHAOS, BossCooldown.ZakumHard)
        one(res, VELLUM, Difficulty.NORMAL, BossCooldown.Vellum)
        one(res, VELLUM, Difficulty.CHAOS, BossCooldown.VellumHard)
        one(res, LOTUS, Difficulty.NORMAL, BossCooldown.Lotus)
        one(res, LOTUS, Difficulty.HARD, BossCooldown.LotusHard)
        one(res, LOTUS, Difficulty.EXTREME, BossCooldown.LotusExtreme)
        one(res, LUCID, Difficulty.EASY, BossCooldown.LucidEasy)
        one(res, LUCID, Difficulty.NORMAL, BossCooldown.Lucid)
        one(res, LUCID, Difficulty.HARD, BossCooldown.LucidHard)
        one(res, WILL, Difficulty.EASY, BossCooldown.WillEasy)
        one(res, WILL, Difficulty.NORMAL, BossCooldown.Will)
        one(res, WILL, Difficulty.HARD, BossCooldown.WillHard)
        one(res, GLOOM, Difficulty.NORMAL, BossCooldown.Gloom)
        one(res, GLOOM, Difficulty.CHAOS, BossCooldown.GloomHard)
        one(res, GUARDIAN_ANGEL_SLIME, Difficulty.NORMAL, BossCooldown.GuardianAngelSlime)
        one(res, GUARDIAN_ANGEL_SLIME, Difficulty.CHAOS, BossCooldown.GuardianAngelSlimeChaos)
        one(res, DARKNELL, Difficulty.NORMAL, BossCooldown.Darknell)
        one(res, DARKNELL, Difficulty.HARD, BossCooldown.DarknellHard)
        one(res, VERUS_HILLA, Difficulty.NORMAL, BossCooldown.VerusHilla)
        one(res, VERUS_HILLA, Difficulty.HARD, BossCooldown.VerusHillaHard)
        one(res, SEREN, Difficulty.NORMAL, BossCooldown.Seren)
        one(res, SEREN, Difficulty.HARD, BossCooldown.SerenHard)
        one(res, SEREN, Difficulty.EXTREME, BossCooldown.SerenExtreme)
        modes(res, KALOS, BossConstants.KALOS_MODE_NAMES, BossConstants.KALOS_CHEST)
        modes(res, KALING, BossConstants.KALING_MODE_NAMES, BossConstants.getKalingChests())
        byBase(
            res, FIRST_ADVERSARY, BossConstants.ADVERSARY_MODE_NAMES, BossConstants.ADVERSARY_BASE,
            BossCooldown.FirstAdversary
        )
        byBase(res, LIMBO, BossConstants.LIMBO_MODE_NAMES, BossConstants.LIMBO_BASE, BossCooldown.Limbo)
        byBase(res, BALDRIX, BossConstants.BALDRIX_MODE_NAMES, BossConstants.BALDRIX_BASE, BossCooldown.Baldrix)
        byBase(
            res, MALEFIC_STAR, BossConstants.MALEFIC_MODE_NAMES, BossConstants.MALEFIC_BASE,
            BossCooldown.MaleficStar
        )
        byBase(res, JUPITER, BossConstants.JUPITER_MODE_NAMES, BossConstants.JUPITER_BASE, BossCooldown.Jupiter)
        return Collections.unmodifiableMap(res)
    }

    private fun one(res: MutableMap<Int, Encounter>, boss: String, difficulty: Difficulty, clear: BossCooldown) {
        for (template in clear.getTemplateIds()) {
            put(res, template, Encounter(boss, difficulty))
        }
    }

    private fun modes(res: MutableMap<Int, Encounter>, boss: String, names: Array<String>, chests: IntArray) {
        for (mode in chests.indices) {
            put(res, chests[mode], Encounter(boss, Difficulty.named(names[mode])))
        }
    }

    /** A cooldown whose templates are per-difficulty offsets from each difficulty's first monster id. */
    private fun byBase(
        res: MutableMap<Int, Encounter>,
        boss: String,
        names: Array<String>,
        bases: IntArray,
        clear: BossCooldown,
    ) {
        for (template in clear.getTemplateIds()) {
            var mode = -1
            for (i in bases.indices) {
                if (template >= bases[i] && (mode < 0 || bases[i] > bases[mode])) {
                    mode = i
                }
            }
            if (mode < 0) {
                throw IllegalStateException("$boss clear $template is below every difficulty's base")
            }
            put(res, template, Encounter(boss, Difficulty.named(names[mode])))
        }
    }

    private fun put(res: MutableMap<Int, Encounter>, template: Int, encounter: Encounter) {
        val before = res.put(template, encounter)
        if (before != null && before != encounter) {
            throw IllegalStateException("Monster $template ends both $before and $encounter")
        }
    }

    /** @return the fight this monster's death ends, or null when the event doesn't count it */
    @JvmStatic
    fun of(templateId: Int): Encounter? = BY_TEMPLATE[templateId]

    /** @return every template the event counts, for the data checks */
    @JvmStatic
    fun all(): Map<Int, Encounter> = BY_TEMPLATE
}
