package net.swordie.ms.client.character.quest

import net.swordie.ms.client.character.Char
import net.swordie.ms.ext.ServerHooks
import net.swordie.ms.handlers.executors.EventManager
import net.swordie.ms.scripts.ScriptManagerImpl
import net.swordie.ms.scripts.ScriptType
import net.swordie.ms.util.Position
import net.swordie.ms.world.field.Field
import net.swordie.ms.world.field.Portal
import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.Logger

/**
 * Bulk quest completions without a "Quest complete!" notice per quest.
 *
 * v271 client: every MESSAGE (179) type 1 record with state 2 runs the quest-complete handling, notice included
 * (only a fixed list of quest ids is exempt); the record carries no flag to keep it quiet. Records that arrive in the
 * CharacterData of a SET_FIELD (completed list) load silently, which is how a character created past its story gets
 * them. So the records are kept back ([QuestManager.isQuiet]) and go out with the CharacterData of the next field
 * entry: the skip's own warp, or a reload of the same map once the player is idle.
 */
object QuietQuests {

    private val log: Logger = LogManager.getLogger(QuietQuests::class.java)

    /** Fewer records than this are just sent (a notice or two beats a map reload). */
    private const val MIN_FOR_RELOAD = 3
    private const val HOLD_MS = 60_000L
    private const val IDLE_TRIES = 60

    private fun qm(chr: Char?): QuestManager? =
        if (chr == null || ServerHooks.isAutomated(chr)) null else chr.getQuestManager()

    @JvmStatic
    fun begin(chr: Char?) {
        val c = chr ?: return
        val qm = qm(c) ?: return
        qm.beginQuiet()
    }

    /**
     * Ends a [begin].
     *
     * @param reload reload the map once idle; otherwise the next map change carries the records (a skip during play)
     */
    @JvmStatic
    fun end(chr: Char?, reload: Boolean) {
        val c = chr ?: return
        val qm = qm(c) ?: return
        qm.endQuiet()
        deliver(c, qm, reload)
    }

    private fun deliver(chr: Char, qm: QuestManager, reload: Boolean) {
        if (qm.isQuiet() || qm.getUntoldCount() == 0) {
            return
        }
        if (qm.getUntoldCount() < MIN_FOR_RELOAD) {
            qm.sendUntold()
        } else if (reload) {
            reloadWhenIdle(chr, 0)
        }
    }

    /** Reloads the map once idle if records are still kept back (a skip asked for in a dialog). */
    @JvmStatic
    fun reloadSoon(chr: Char?) {
        val c = chr ?: return
        val qm = qm(c) ?: return
        deliver(c, qm, true)
    }

    /** Keeps records back until the next field change (a tutorial's skip, which warps at its end). */
    @JvmStatic
    fun holdUntilWarp(chr: Char?) {
        val c = chr ?: return
        val qm = qm(c) ?: return
        qm.holdForNextField()
        EventManager.addEvent({
            if (qm.isHeldForField()) { // the script didn't warp
                qm.releaseHold()
                deliver(c, qm, true)
            }
        }, HOLD_MS)
    }

    /** @return whether a script, a question or a UI lock is open: a reload now would cut it off */
    @JvmStatic
    fun busy(chr: Char): Boolean {
        val sm: ScriptManagerImpl = chr.getScriptManager()
        return sm.isActive(ScriptType.Npc) || sm.isActive(ScriptType.Quest) || sm.isActive(ScriptType.Field) ||
            sm.isActive(ScriptType.FirstEnterField) || sm.isWaitingForAnswer() || sm.isUiLocked()
    }

    private fun reloadWhenIdle(chr: Char, tries: Int) {
        EventManager.addEvent({
            try {
                val qm = chr.getQuestManager()
                val field: Field? = chr.getField()
                if (!chr.isOnline() || chr.getClient() == null || field == null || qm == null ||
                    qm.getUntoldCount() == 0 || qm.isQuiet()
                ) {
                    return@addEvent
                }
                if (chr.getInstance() != null || field.getInstance() != null) {
                    return@addEvent // the next map change out of it carries them
                }
                if (busy(chr) || chr.getHP() <= 0) {
                    if (tries < IDLE_TRIES) {
                        reloadWhenIdle(chr, tries + 1)
                    }
                    return@addEvent
                }
                chr.warp(field, nearestPortal(field, chr.getPosition()), true)
            } catch (e: Exception) {
                log.error("Could not reload the map for the quest records of " + chr.getName(), e)
            }
        }, 1000)
    }

    /** @return the portal of the field nearest to pos (its "sp" portal when pos is unknown) */
    @JvmStatic
    fun nearestPortal(field: Field, pos: Position?): Portal? {
        var best: Portal? = field.getInfo().getPortalByName("sp")
        if (pos == null) {
            return best
        }
        var bestDist: Double = if (best == null) Double.MAX_VALUE else pos.distanceTo(Position(best.getX(), best.getY()))
        for (p in field.getInfo().getPortals()) {
            val d = pos.distanceTo(Position(p.getX(), p.getY()))
            if (d < bestDist) {
                best = p
                bestDist = d
            }
        }
        return best
    }
}
