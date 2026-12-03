package net.swordie.ms.ext

import com.sun.net.httpserver.HttpServer
import net.swordie.ms.client.character.Char
import net.swordie.ms.life.movement.MovementInfo
import net.swordie.ms.scripts.ScriptType
import net.swordie.ms.world.field.Field
import org.apache.logging.log4j.LogManager
import java.util.ServiceLoader
import java.util.concurrent.CopyOnWriteArrayList

/**
 * Hook points for [ServerExtension]s. Every hook does nothing until an extension registers an implementation, so the
 * server runs the same without any.
 *
 * [Hooks] is an interface with bodies because `WebsiteExtension` implements it and so do about a dozen test hooks, and
 * they implement all of them: Java gets a real compiled default method from Kotlin's `DefaultImpls`, and
 * `WebsiteExtension` does `Hooks.super.foo(...)` to reach it. The lookup methods are `@JvmStatic` because the server
 * calls them from everywhere.
 */
object ServerHooks {

    private val log = LogManager.getLogger()

    /**
     * The hooks an extension can answer. Every method has a no-op body, so an implementation only overrides the ones
     * it cares about.
     */
    interface Hooks {
        /** Characters played by the server itself rather than a client. */
        fun isAutomated(chr: Char): Boolean = false

        /**
         * Automated characters that skip the class tutorials and story quests: they take each tutorial's own skip and
         * enter every boss and area without the story.
         */
        fun skipsStories(chr: Char): Boolean = false

        /** Automated characters that still pay every player cost and take the player odds. */
        fun paysPlayerCosts(chr: Char): Boolean = false

        /** Mesos left a character (`sink`: the progression log's sink key, "transfer" for trades). */
        fun onMesosSpent(chr: Char, amount: Long, sink: String?) {
        }

        /** Characters left out of public listings. */
        fun isUnlisted(chr: Char): Boolean = false

        /** An SQL fragment ("AND ...") leaving automated logins out of a query on the users table. */
        fun sqlExcludeAutomated(userAlias: String): String = ""

        /** An SQL fragment ("AND ...") leaving unlisted logins out of a query on the users table. */
        fun sqlExcludeUnlisted(userAlias: String): String = ""

        fun automatedOnline(): Int = 0

        /** Test characters don't join party searches and aren't announced. */
        fun isTestCharacter(chr: Char): Boolean = false

        fun involvesTestCharacter(charIds: Collection<Int>): Boolean = false

        fun onUserMove(chr: Char, movementInfo: MovementInfo) {
        }

        fun onLogout(chr: Char) {
        }

        fun onScriptMissing(chr: Char, type: ScriptType, name: String) {
        }

        /** @return a token passed back to [onScriptEnd], or null */
        fun onScriptStart(chr: Char): Any? = null

        fun onScriptError(chr: Char, name: String, type: ScriptType, message: String) {
        }

        fun onScriptEnd(token: Any?) {
        }

        fun onWorldNews(text: String) {
        }

        /** @return whether this `!` command was handled */
        fun adminCommand(chr: Char, args: Array<String>): Boolean = false

        /** @return whether this `@` command was handled */
        fun playerCommand(chr: Char, args: Array<String>): Boolean = false

        /** Adds contexts to the web API's HTTP server. */
        fun onWebServer(server: HttpServer) {
        }

        /** No client is there to see what automated characters do on this field. */
        fun isUnwatched(field: Field): Boolean = false

        /** Lets this member into the leader's boss run while on that boss's cooldown. */
        fun ignoresBossCooldown(member: Char, leader: Char): Boolean = false

        /** A quest's name for chat lines, or null to leave it to the next hook. */
        fun questName(questId: Int): String? = null

        /** New logins can't take this name (an extension's own logins use it). */
        fun isReservedLoginName(name: String): Boolean = false
    }

    private val hooks: MutableList<Hooks> = CopyOnWriteArrayList()
    private val extensions = ArrayList<ServerExtension>()

    @JvmStatic
    fun register(h: Hooks) {
        hooks.add(h)
    }

    @JvmStatic
    fun unregister(h: Hooks) {
        hooks.remove(h)
    }

    /** Finds the extensions on the classpath and lets them install their hooks. */
    @JvmStatic
    fun load() {
        for (ext in ServiceLoader.load(ServerExtension::class.java)) {
            try {
                ext.install()
                extensions.add(ext)
                log.info("Loaded extension " + ext.javaClass.simpleName)
            } catch (e: Exception) {
                log.error("Could not load extension " + ext.javaClass.name, e)
            }
        }
    }

    /** Installs only the extension of this class name (test server: the bots without the other extensions). */
    @JvmStatic
    fun loadOnly(className: String) {
        // by provider type, so the other extensions aren't even constructed
        for (provider in ServiceLoader.load(ServerExtension::class.java).stream()
            .filter { p -> p.type().name == className }.toList()) {
            try {
                val ext = provider.get()
                ext.install()
                extensions.add(ext)
                log.info("Loaded extension " + ext.javaClass.simpleName + " (only)")
            } catch (e: Exception) {
                log.error("Could not load extension $className", e)
            }
        }
    }

    @JvmStatic
    fun serverStarted() {
        for (ext in extensions) {
            try {
                ext.onServerStarted()
            } catch (e: Exception) {
                log.error("Extension " + ext.javaClass.name + " failed to start", e)
            }
        }
    }

    @JvmStatic
    fun isReservedLoginName(name: String): Boolean = hooks.any { it.isReservedLoginName(name) }

    /** Null-safe: the social-bot shims ask this about characters that may be gone. */
    @JvmStatic
    fun isAutomated(chr: Char?): Boolean = chr != null && hooks.any { it.isAutomated(chr) }

    @JvmStatic
    fun skipsStories(chr: Char): Boolean = hooks.any { it.skipsStories(chr) }

    /** Players, and the automated characters that pay as players do. */
    @JvmStatic
    fun paysAsPlayer(chr: Char): Boolean {
        if (!isAutomated(chr)) {
            return true
        }
        return hooks.any { it.paysPlayerCosts(chr) }
    }

    @JvmStatic
    fun mesosSpent(chr: Char, amount: Long, sink: String?) {
        for (h in hooks) {
            try {
                h.onMesosSpent(chr, amount, sink)
            } catch (e: Exception) {
                log.error("onMesosSpent hook failed", e)
            }
        }
    }

    @JvmStatic
    fun isUnlisted(chr: Char): Boolean = hooks.any { it.isUnlisted(chr) }

    @JvmStatic
    fun sqlExcludeAutomated(userAlias: String): String = hooks.joinToString("") { it.sqlExcludeAutomated(userAlias) }

    @JvmStatic
    fun sqlExcludeUnlisted(userAlias: String): String = hooks.joinToString("") { it.sqlExcludeUnlisted(userAlias) }

    @JvmStatic
    fun automatedOnline(): Int = hooks.sumOf { it.automatedOnline() }

    @JvmStatic
    fun isTestCharacter(chr: Char): Boolean = hooks.any { it.isTestCharacter(chr) }

    @JvmStatic
    fun involvesTestCharacter(charIds: Collection<Int>): Boolean = hooks.any { it.involvesTestCharacter(charIds) }

    @JvmStatic
    fun onUserMove(chr: Char, movementInfo: MovementInfo) {
        for (h in hooks) {
            h.onUserMove(chr, movementInfo)
        }
    }

    @JvmStatic
    fun onLogout(chr: Char) {
        for (h in hooks) {
            h.onLogout(chr)
        }
    }

    @JvmStatic
    fun onScriptMissing(chr: Char, type: ScriptType, name: String) {
        for (h in hooks) {
            h.onScriptMissing(chr, type, name)
        }
    }

    /** @return the tokens to hand to [onScriptEnd] */
    @JvmStatic
    fun onScriptStart(chr: Char): Array<Any?>? {
        if (hooks.isEmpty()) {
            return null
        }
        val tokens = arrayOfNulls<Any>(hooks.size)
        for (i in tokens.indices) {
            tokens[i] = hooks[i].onScriptStart(chr)
        }
        return tokens
    }

    @JvmStatic
    fun onScriptError(chr: Char, name: String, type: ScriptType, message: String) {
        for (h in hooks) {
            h.onScriptError(chr, name, type, message)
        }
    }

    @JvmStatic
    fun onScriptEnd(tokens: Array<Any?>?) {
        if (tokens == null) {
            return
        }
        // a hook registered between the script's start and its end must not shift the tokens of the others
        for (i in tokens.indices) {
            if (i < hooks.size) {
                hooks[i].onScriptEnd(tokens[i])
            }
        }
    }

    @JvmStatic
    fun onWorldNews(text: String) {
        for (h in hooks) {
            h.onWorldNews(text)
        }
    }

    @JvmStatic
    fun adminCommand(chr: Char, args: Array<String>): Boolean = hooks.any { it.adminCommand(chr, args) }

    @JvmStatic
    fun playerCommand(chr: Char, args: Array<String>): Boolean = hooks.any { it.playerCommand(chr, args) }

    @JvmStatic
    fun onWebServer(server: HttpServer) {
        for (h in hooks) {
            h.onWebServer(server)
        }
    }

    @JvmStatic
    fun isUnwatched(field: Field): Boolean = hooks.any { it.isUnwatched(field) }

    @JvmStatic
    fun ignoresBossCooldown(member: Char, leader: Char): Boolean = hooks.any { it.ignoresBossCooldown(member, leader) }

    /** `"quest 34330 'name'"`, or `"quest 34330"` when no hook knows the name. */
    @JvmStatic
    fun questName(questId: Int): String {
        for (h in hooks) {
            val name = h.questName(questId)
            if (name != null) {
                return name
            }
        }
        return "quest $questId"
    }
}
