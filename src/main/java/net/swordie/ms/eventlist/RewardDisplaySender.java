package net.swordie.ms.eventlist;

import net.swordie.ms.Server;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.packet.RewardDisplayPacket;
import net.swordie.ms.eventlist.RewardDisplay.DisplayList;
import net.swordie.ms.world.settings.WorldFeatureService;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.Collection;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * When a client is sent its reward display list: at channel entry, and to the online characters of the worlds whose
 * runs or Winter Countdown changed. Only a client whose hook announced the format is sent it, and a list whose
 * revision is the one that client was last sent is not sent again.
 */
public final class RewardDisplaySender {
    private static final Logger log = LogManager.getLogger(RewardDisplaySender.class);
    private static final String WINTER_KEY_PREFIX = "winter_";

    private RewardDisplaySender() {
    }

    /** At channel entry the list is always sent: the client's overrides outlive a connection, so even an empty list clears them. */
    public static void onEnter(Char chr) {
        onEnter(chr, RewardDisplay::forCharacter);
    }

    static void onEnter(Char chr, Function<Char, DisplayList> lists) {
        Client client = chr.getClient();
        if (client == null || client.getDisplayFormat() != RewardDisplayPacket.FORMAT) {
            return;
        }
        synchronized (client.getDisplayLock()) {
            client.setDisplayRevisionSent(null);
            send(chr, client, lists.apply(chr));
        }
    }

    /** Sends the online characters of these worlds the list they now have, unless that is the one they were sent. */
    public static void worldsChanged(Collection<Integer> worldIds) {
        worldsChanged(worldIds, Server.getInstance().getAllOnlineCharacters(), RewardDisplay::forCharacter);
    }

    static void worldsChanged(Collection<Integer> worldIds, Collection<Char> online,
                              Function<Char, DisplayList> lists) {
        for (Char chr : online) {
            Client client = chr.getClient();
            if (chr.getAccount() == null || !worldIds.contains(chr.getAccount().getWorldId()) || client == null
                    || client.getDisplayFormat() != RewardDisplayPacket.FORMAT) {
                continue;
            }
            try {
                synchronized (client.getDisplayLock()) {
                    send(chr, client, lists.apply(chr));
                }
            } catch (RuntimeException e) {
                log.error("The reward display of " + chr.getName() + " is sent at their next channel entry", e);
            }
        }
    }

    /** A saved or switched Winter Countdown setting changes the rewards and dates its world's windows show. */
    public static void watchWinter(WorldFeatureService service, Supplier<Collection<Char>> online) {
        watchWinter(service, online, RewardDisplay::forCharacter);
    }

    static void watchWinter(WorldFeatureService service, Supplier<Collection<Char>> online,
                            Function<Char, DisplayList> lists) {
        service.addListener((worldId, changed) -> {
            if (changed.stream().anyMatch(f -> f.getKey().startsWith(WINTER_KEY_PREFIX))) {
                worldsChanged(Set.of(worldId), online.get(), lists);
            }
        });
    }

    private static void send(Char chr, Client client, DisplayList list) {
        Integer last = client.getDisplayRevisionSent();
        if (last != null && last == list.revision()) {
            return;
        }
        chr.write(RewardDisplayPacket.of(list));
        client.setDisplayRevisionSent(list.revision());
    }
}
