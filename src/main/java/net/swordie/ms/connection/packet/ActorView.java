package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.header.OutHeader;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

public final class ActorView {

    private static final Logger log = LogManager.getLogger(ActorView.class);

    private final Map<Integer, Set<Integer>> held = new HashMap<>();
    private boolean loggedHeldBack;
    private int heldBack;
    private int createdFirst;

    public static boolean concerns(OutPacket packet) {
        return packet.getActorNote() != null || packet.getHeader() == OutHeader.SET_FIELD.getValue();
    }

    public synchronized boolean holds(int ownerId, int objectId) {
        Set<Integer> ids = held.get(ownerId);
        return ids != null && ids.contains(objectId);
    }

    public synchronized boolean holdsAny(int ownerId) {
        return held.containsKey(ownerId);
    }

    public synchronized Set<Integer> idsOf(int ownerId) {
        Set<Integer> ids = held.get(ownerId);
        return ids == null ? Set.of() : new TreeSet<>(ids);
    }

    public synchronized int heldBack() {
        return heldBack;
    }

    public synchronized int createdFirst() {
        return createdFirst;
    }

    public synchronized boolean admit(Char receiver, OutPacket packet) {
        ActorNote note = packet.getActorNote();
        if (packet.getHeader() == OutHeader.SET_FIELD.getValue()) {
            held.clear();
            loggedHeldBack = false;
            if (note != null) {
                add(note);
            }
            return true;
        }
        if (note == null) {
            return true;
        }
        switch (note.kind()) {
            case ENTER:
                held.remove(note.ownerId());
                add(note);
                return true;
            case LEAVE:
                held.remove(note.ownerId());
                return true;
            case CREATE:
                destroyStale(receiver, note);
                add(note);
                return true;
            case DESTROY:
                return remove(note);
            case RPC:
                return holdsAll(note) || heldBack(receiver, note);
            case UPDATE:
                return holdsAll(note) || createFirst(receiver, note) || heldBack(receiver, note);
            default:
                add(note);
                return true;
        }
    }

    private void add(ActorNote note) {
        if (note.ids().length == 0) {
            return;
        }
        Set<Integer> ids = held.computeIfAbsent(note.ownerId(), k -> new HashSet<>());
        for (int id : note.ids()) {
            ids.add(id);
        }
    }

    private boolean remove(ActorNote note) {
        Set<Integer> ids = held.get(note.ownerId());
        if (ids == null) {
            return false;
        }
        boolean any = false;
        for (int id : note.ids()) {
            any |= ids.remove(id);
        }
        if (ids.isEmpty()) {
            held.remove(note.ownerId());
        }
        return any;
    }

    private boolean holdsAll(ActorNote note) {
        Set<Integer> ids = held.get(note.ownerId());
        if (ids == null) {
            return false;
        }
        for (int id : note.ids()) {
            if (!ids.contains(id)) {
                return false;
            }
        }
        return true;
    }

    private void destroyStale(Char receiver, ActorNote create) {
        Set<Integer> ids = held.get(create.ownerId());
        if (ids == null) {
            return;
        }
        Set<Integer> stale = new TreeSet<>(ids);
        for (int id : create.ids()) {
            stale.remove(id);
        }
        if (!stale.isEmpty()) {
            receiver.write(ActorPacket.destroy(create.ownerId(), stale));
        }
    }

    private boolean createFirst(Char receiver, ActorNote update) {
        OutPacket create = update.source() == null ? null : update.source().actorCreate(receiver);
        ActorNote made = create == null ? null : create.getActorNote();
        if (made == null || made.kind() != ActorNote.Kind.CREATE || made.ownerId() != update.ownerId()
                || !covers(made, update)) {
            return false;
        }
        createdFirst++;
        log.info("[Actors] {} is sent the actors of character {} before a change to them", receiver.getName(),
                update.ownerId());
        receiver.write(create);
        return true;
    }

    private static boolean covers(ActorNote create, ActorNote update) {
        Set<Integer> ids = new HashSet<>();
        for (int id : create.ids()) {
            ids.add(id);
        }
        for (int id : update.ids()) {
            if (!ids.contains(id)) {
                return false;
            }
        }
        return true;
    }

    private boolean heldBack(Char receiver, ActorNote note) {
        heldBack++;
        if (!loggedHeldBack) {
            loggedHeldBack = true;
            log.info("[Actors] held back from {}: {} on object {} of character {}, which its client does not have"
                            + " (later ones in this map at debug)", receiver.getName(), note.kind(),
                    note.ids().length == 0 ? "-" : Integer.toHexString(note.ids()[0]), note.ownerId());
        } else {
            log.debug("[Actors] held back from {}: {} on object {} of character {}", receiver.getName(), note.kind(),
                    note.ids().length == 0 ? "-" : Integer.toHexString(note.ids()[0]), note.ownerId());
        }
        return false;
    }
}
