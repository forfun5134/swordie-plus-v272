package net.swordie.ms.client.character

import net.swordie.ms.constants.JobConstants
import net.swordie.ms.constants.QuestConstants
import net.swordie.ms.enums.BossCooldown
import java.util.EnumMap
import java.util.EnumSet

/**
 * The story quests GMS asks for before a boss (Etc.wz/BossParty.img QuestDemand: any one of a boss's quests will do).
 * Players need them unless their world's boss window skips them (boss_ui_ignore_quests); bots on a job path and
 * Challenger World characters don't (ContentAccess).
 *
 * As in the data: Zero needs its own story (40905) for every boss, and some jobs have their own Magnus and Arkarium
 * quest ("Except"); for the bosses with a world share record ("wsr"), another character on the account that did the
 * quest is enough.
 *
 * GMS v272 (patch notes, "Boss Prerequisite Quest Removal") dropped the quest requirement of every boss before the
 * Arcane River region except Root Abyss and Gollux: only the level applies. [QUEST_FREE] lists those; their entries in
 * [QUESTS] stay for the boss window, which is still told only what the character really completed (the v272 window is
 * not known on GMS yet: reporting them done for everyone would also show those story quests as done).
 */
object BossPrereqModule {

    /** Zero's story: BossParty's Except 101 asks for it at every boss. */
    const val ZERO_STORY: Int = 40905

    /** The end of Zero's story, Act 2: Kai's allowedCondition also asks a Zero for it (queststate 40914 2). */
    const val ZERO_LAST_STORY: Int = QuestConstants.ZERO_LAST_QUEST

    /** Bosses that ask a Zero for the end of its story (BossParty.img: only Kai, 36). */
    private val ZERO_LAST_STORY_BOSSES: MutableSet<BossCooldown> = EnumSet.of(BossCooldown.Kai)

    private val QUESTS: MutableMap<BossCooldown, IntArray> = EnumMap(BossCooldown::class.java)

    /** Bosses whose quest also counts when another character on the account did it (wsr). */
    private val ACCOUNT_WIDE: MutableSet<BossCooldown> = EnumSet.noneOf(BossCooldown::class.java)

    /** Fights the boss window (and so its Zero rule) doesn't cover. */
    private val NO_BOSS_WINDOW: MutableSet<BossCooldown> = EnumSet.of(
        BossCooldown.Akechi, BossCooldown.Gollux,
        BossCooldown.Ranmaru, BossCooldown.RanmaruHard, BossCooldown.ScarlionTarga, BossCooldown.Dorothy
    )

    /** v272: the bosses before Arcane River, bar Root Abyss (Pierre, Von Bon, Queen, Vellum) and Gollux: level only. */
    private val QUEST_FREE: MutableSet<BossCooldown> = EnumSet.of(
        BossCooldown.ZakumEasy, BossCooldown.Zakum,
        BossCooldown.ZakumHard, BossCooldown.HorntailEasy, BossCooldown.Horntail, BossCooldown.HorntailHard,
        BossCooldown.Hilla, BossCooldown.HillaHard, BossCooldown.VonLeonEasy, BossCooldown.VonLeon,
        BossCooldown.VonLeonHard, BossCooldown.ArkariumEasy, BossCooldown.Arkarium, BossCooldown.MagnusEasy,
        BossCooldown.Magnus, BossCooldown.MagnusHard, BossCooldown.PinkBean, BossCooldown.PinkBeanHard,
        BossCooldown.CygnusEasy, BossCooldown.Cygnus, BossCooldown.OmniCln, BossCooldown.PapulatusEasy,
        BossCooldown.Papulatus, BossCooldown.PapulatusHard, BossCooldown.Lotus, BossCooldown.LotusHard,
        BossCooldown.LotusExtreme, BossCooldown.Damien, BossCooldown.DamienHard
    )

    /** The job-specific Magnus and Arkarium quests of [getQuests], also not asked for any more. */
    private val QUEST_FREE_JOB_QUESTS: IntArray = intArrayOf(31498, 34735, 31686, 31198)

    private fun q(quests: IntArray, accountWide: Boolean, vararg bosses: BossCooldown) {
        for (bc in bosses) {
            QUESTS[bc] = quests
            if (accountWide) {
                ACCOUNT_WIDE.add(bc)
            }
        }
    }

    init {
        q(
            intArrayOf(30007), false, BossCooldown.Pierre, BossCooldown.PierreHard, BossCooldown.VonBon,
            BossCooldown.VonBonHard, BossCooldown.Queen, BossCooldown.QueenHard, BossCooldown.Vellum,
            BossCooldown.VellumHard
        )
        q(intArrayOf(1562, 3170), true, BossCooldown.VonLeonEasy, BossCooldown.VonLeon, BossCooldown.VonLeonHard)
        q(intArrayOf(31179), true, BossCooldown.ArkariumEasy, BossCooldown.Arkarium)
        q(intArrayOf(38858, 31833), true, BossCooldown.MagnusEasy, BossCooldown.Magnus, BossCooldown.MagnusHard)
        q(intArrayOf(3521), true, BossCooldown.PinkBean, BossCooldown.PinkBeanHard)
        q(intArrayOf(31152), true, BossCooldown.CygnusEasy, BossCooldown.Cygnus)
        q(intArrayOf(3496), true, BossCooldown.OmniCln)
        q(intArrayOf(3470), true, BossCooldown.PapulatusEasy, BossCooldown.Papulatus, BossCooldown.PapulatusHard)
        q(intArrayOf(34330), false, BossCooldown.LucidEasy, BossCooldown.Lucid, BossCooldown.LucidHard)
        q(intArrayOf(37871), false, BossCooldown.WillEasy, BossCooldown.Will, BossCooldown.WillHard)
        q(intArrayOf(36772), false, BossCooldown.VerusHilla, BossCooldown.VerusHillaHard)
        q(intArrayOf(35632), false, BossCooldown.Gloom, BossCooldown.GloomHard)
        q(intArrayOf(35815), false, BossCooldown.Darknell, BossCooldown.DarknellHard, BossCooldown.BlackMage)
        q(intArrayOf(39921), false, BossCooldown.Seren, BossCooldown.SerenHard, BossCooldown.SerenExtreme)
        q(intArrayOf(36013), true, BossCooldown.GuardianAngelSlime, BossCooldown.GuardianAngelSlimeChaos)
        q(intArrayOf(38214), false, BossCooldown.Kalos)
        q(intArrayOf(38401), false, BossCooldown.Kaling)
        q(intArrayOf(38319), false, BossCooldown.FirstAdversary)
        q(intArrayOf(38702), false, BossCooldown.Limbo)
        q(intArrayOf(36996), false, BossCooldown.Baldrix)
        q(intArrayOf(36549), false, BossCooldown.MaleficStar)
        q(intArrayOf(36873), false, BossCooldown.Jupiter)
    }

    private fun isMagnus(bc: BossCooldown): Boolean {
        return bc === BossCooldown.MagnusEasy || bc === BossCooldown.Magnus || bc === BossCooldown.MagnusHard
    }

    private fun isArkarium(bc: BossCooldown): Boolean {
        return bc === BossCooldown.ArkariumEasy || bc === BossCooldown.Arkarium
    }

    /**
     * Whether this character must have done the bosses' story quests: not where the boss window skips them
     * ([BossUiAccess.isBypassOn]: a Challenger World, the world's boss_ui_ignore_quests, bots that unlock all),
     * so the window's Enter and the entry NPCs agree with the buttons it shows.
     */
    @JvmStatic
    fun needsPrereqs(chr: Char?): Boolean {
        return chr != null && chr.getQuestManager() != null && !BossUiAccess.isBypassOn(chr)
    }

    /** @return whether GMS v272 asks no story quest for this boss, only its level */
    @JvmStatic
    fun isQuestFree(bc: BossCooldown?): Boolean {
        return bc != null && QUEST_FREE.contains(bc)
    }

    /**
     * @return whether this quest is asked for only by bosses that need no quest in v272 (for the boss window, once a
     * GMS shows what v272 tells it)
     */
    @JvmStatic
    fun isQuestFreeQuest(questId: Int): Boolean {
        for (q in QUEST_FREE_JOB_QUESTS) {
            if (q == questId) {
                return true
            }
        }
        var free = false
        for ((bc, quests) in QUESTS) {
            for (q in quests) {
                if (q == questId) {
                    if (!QUEST_FREE.contains(bc)) {
                        return false
                    }
                    free = true
                }
            }
        }
        return free
    }

    /** @return the boss's quests for this character's job (any one of them will do), or an empty array */
    @JvmStatic
    fun getQuests(chr: Char?, bc: BossCooldown?): IntArray {
        if (bc == null) {
            return IntArray(0)
        }
        val job = if (chr == null) 0 else chr.getJob().toInt()
        if (isMagnus(bc) && JobConstants.isKaiser(job)) {
            return intArrayOf(38858, 31498)
        }
        if (isMagnus(bc) && JobConstants.isCadena(job)) {
            return intArrayOf(38858, 34735)
        }
        if (isMagnus(bc) && JobConstants.isAngelicBuster(job)) {
            return intArrayOf(38858, 31686)
        }
        if (isArkarium(bc) && JobConstants.isZero(job)) {
            return intArrayOf(31198)
        }
        return QUESTS[bc] ?: IntArray(0)
    }

    private fun doneOnAccount(chr: Char, quest: Int): Boolean {
        val account = chr.getAccount()
        if (account == null || account.getCharacters() == null) {
            return false
        }
        for (other in account.getCharacters()!!) {
            try {
                if (other != null && other.getId() != chr.getId() && other.getQuestManager() != null &&
                    other.getQuestManager()!!.hasQuestCompleted(quest)
                ) {
                    return true
                }
            } catch (ignored: Exception) {
                // a character whose quests aren't loaded doesn't count
            }
        }
        return false
    }

    /** @return the quest this character still has to complete before this boss, or 0 */
    @JvmStatic
    fun getMissingQuest(chr: Char?, bc: BossCooldown?): Int {
        if (bc == null || QUEST_FREE.contains(bc) || !needsPrereqs(chr)) {
            return 0
        }
        val c = chr!!
        val qm = c.getQuestManager()!!
        val job = c.getJob().toInt()
        if (JobConstants.isZero(job) && !NO_BOSS_WINDOW.contains(bc) && !qm.hasQuestCompleted(ZERO_STORY)) {
            return ZERO_STORY
        }
        if (JobConstants.isZero(job) && ZERO_LAST_STORY_BOSSES.contains(bc) &&
            !qm.hasQuestCompleted(ZERO_LAST_STORY)
        ) {
            return ZERO_LAST_STORY
        }
        val quests = getQuests(c, bc)
        if (quests.isEmpty()) {
            return 0
        }
        for (q in quests) {
            // or shown completed by the boss window bypass (BossUiAccess). Its client hides the quest then,
            // so it can't be done and the boss would stay shut for good.
            if (qm.hasQuestCompleted(q) || BossUiAccess.isShownCompleted(c, q)) {
                return 0
            }
        }
        if (ACCOUNT_WIDE.contains(bc)) {
            for (q in quests) {
                if (doneOnAccount(c, q)) {
                    return 0
                }
            }
        }
        return quests[0]
    }

    /** For chat lines (no client tags): "quest 34330 'name'". */
    @JvmStatic
    fun questName(questId: Int): String {
        return net.swordie.ms.ext.ServerHooks.questName(questId)
    }

    /** The entry NPC's answer, as in GMS (#y shows the quest's name on the client). */
    @JvmStatic
    fun getMessage(who: String?, questId: Int): String {
        return (who ?: "You") + " must complete the quest #b#y" + questId + "##k before entering."
    }
}
