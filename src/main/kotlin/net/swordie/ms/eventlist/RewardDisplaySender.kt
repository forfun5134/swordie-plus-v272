package net.swordie.ms.eventlist

import net.swordie.ms.Server
import net.swordie.ms.client.Client
import net.swordie.ms.client.character.Char
import net.swordie.ms.connection.packet.RewardDisplayPacket
import net.swordie.ms.eventlist.RewardDisplay.DisplayList
import net.swordie.ms.world.settings.WorldFeatureService
import org.apache.logging.log4j.LogManager
import java.util.function.Function
import java.util.function.Supplier

/**
 * When a client is sent its reward display list: at channel entry, and to the online characters of the worlds whose
 * runs or Winter Countdown changed. Only a client whose hook announced the format is sent it, and a list whose
 * revision is the one that client was last sent is not sent again.
 */
object RewardDisplaySender {

    private val log = LogManager.getLogger()

    private const val WINTER_KEY_PREFIX = "winter_"

    /** At channel entry the list is always sent: the client's overrides outlive a connection, so even an empty list clears them. */
    @JvmStatic
    fun onEnter(chr: Char) {
        onEnter(chr, Function { c -> RewardDisplay.forCharacter(c) })
    }

    @JvmStatic
    fun onEnter(chr: Char, lists: Function<Char, DisplayList>) {
        val client = chr.client ?: return
        if (client.displayFormat != RewardDisplayPacket.FORMAT) {
            return
        }
        synchronized(client.displayLock) {
            client.displayRevisionSent = null
            send(chr, client, lists.apply(chr))
        }
    }

    /** Sends the online characters of these worlds the list they now have, unless that is the one they were sent. */
    @JvmStatic
    fun worldsChanged(worldIds: Collection<Int>) {
        worldsChanged(
            worldIds,
            Server.getInstance().getAllOnlineCharacters(),
            Function { c -> RewardDisplay.forCharacter(c) },
        )
    }

    @JvmStatic
    fun worldsChanged(worldIds: Collection<Int>, online: Collection<Char>, lists: Function<Char, DisplayList>) {
        for (chr in online) {
            val client = chr.client
            if (chr.account == null || !worldIds.contains(chr.account!!.worldId) || client == null ||
                client.displayFormat != RewardDisplayPacket.FORMAT
            ) {
                continue
            }
            try {
                synchronized(client.displayLock) {
                    send(chr, client, lists.apply(chr))
                }
            } catch (e: RuntimeException) {
                log.error("The reward display of " + chr.name + " is sent at their next channel entry", e)
            }
        }
    }

    /** A saved or switched Winter Countdown setting changes the rewards and dates its world's windows show. */
    @JvmStatic
    fun watchWinter(service: WorldFeatureService, online: Supplier<Collection<Char>>) {
        watchWinter(service, online, Function { c -> RewardDisplay.forCharacter(c) })
    }

    @JvmStatic
    fun watchWinter(service: WorldFeatureService, online: Supplier<Collection<Char>>, lists: Function<Char, DisplayList>) {
        service.addListener { worldId, changed ->
            if (changed.stream().anyMatch { f -> f.key.startsWith(WINTER_KEY_PREFIX) }) {
                worldsChanged(setOf(worldId), online.get(), lists)
            }
        }
    }

    private fun send(chr: Char, client: Client, list: DisplayList) {
        val last = client.displayRevisionSent
        if (last != null && last == list.revision()) {
            return
        }
        chr.write(RewardDisplayPacket.of(list))
        client.displayRevisionSent = list.revision()
    }
}
