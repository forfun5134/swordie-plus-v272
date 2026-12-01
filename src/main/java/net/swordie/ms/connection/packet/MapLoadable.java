package net.swordie.ms.connection.packet;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.util.Position;
import net.swordie.ms.world.field.MapTaggedObject;

import java.util.Collections;
import java.util.List;
import java.util.Set;

/**
 * @author Sjonnie
 * Created on 11/27/2018.
 */
public class MapLoadable {

    public static final List<String> HIDDEN_EVENT_TAGS = List.of("GLGOWEST1", "GLGOWEST2", "JPKonosuba1", "JPKonosuba2");
    private static final int FADE_DEFAULT = -1;

    public static OutPacket tagFade(String tag, boolean visible, int durationMs) {
        OutPacket outPacket = new OutPacket(OutHeader.FIELD_TAG_FADE);

        outPacket.encodeString(tag);
        outPacket.encodeInt(visible ? 1 : 0);
        outPacket.encodeInt(durationMs);

        return outPacket;
    }

    public static OutPacket tagGroups(List<String> first, List<String> second) {
        OutPacket outPacket = new OutPacket(OutHeader.FIELD_TAG_GROUPS);

        for (List<String> tags : List.of(first, second)) {
            outPacket.encodeShort(tags.size());
            tags.forEach(outPacket::encodeString);
        }

        return outPacket;
    }

    public static OutPacket tagStateInit(List<String> hiddenTags) {
        OutPacket outPacket = new OutPacket(OutHeader.FIELD_TAG_STATE_INIT);

        outPacket.encodeInt(hiddenTags.size());
        for (String tag : hiddenTags) {
            outPacket.encodeString(tag);
            outPacket.encodeByte(false);
            outPacket.encodeByte(false);
            outPacket.encodeInt(FADE_DEFAULT);
        }

        return outPacket;
    }

    /** One tag's state: shown or hidden, fading over fadeMs. */
    public static OutPacket tagState(String tag, boolean visible, int fadeMs) {
        OutPacket outPacket = new OutPacket(OutHeader.FIELD_TAG_STATE_INIT);

        outPacket.encodeInt(1);
        outPacket.encodeString(tag);
        outPacket.encodeByte(visible);
        outPacket.encodeByte(false);
        outPacket.encodeInt(fadeMs);

        return outPacket;
    }

    public static OutPacket eventTagStateInit() {
        return tagStateInit(HIDDEN_EVENT_TAGS);
    }

    public static OutPacket setMapTaggedObjectVisible(MapTaggedObject object) {
        return setMapTaggedObjectVisible(Collections.singleton(object));
    }

    public static OutPacket setMapTaggedObjectVisible(Set<MapTaggedObject> objects) {
        OutPacket outPacket = new OutPacket(OutHeader.SET_MAP_TAGGED_OBJECT_VISISBLE);

        // int count (v271 0x143ad52e0; 272.3 opcode 130). The byte-count toggles in the GMS v272.3 capture are
        // SET_MAP_TAGGED_OBJECT_SMOOTH_VISIBLE (opcode 129), see setMapTaggedObjectSmoothVisible.
        outPacket.encodeInt(objects.size());
        for (MapTaggedObject mto : objects) {
            outPacket.encode(mto);
        }

        return outPacket;
    }

    public static OutPacket setMapTaggedObjectSmoothVisible(MapTaggedObject object) {
        return setMapTaggedObjectSmoothVisible(Collections.singleton(object));
    }

    public static OutPacket setMapTaggedObjectSmoothVisible(Set<MapTaggedObject> objects) {
        OutPacket outPacket = new OutPacket(OutHeader.SET_MAP_TAGGED_OBJECT_SMOOTH_VISIBLE);

        outPacket.encodeByte(objects.size());
        for (MapTaggedObject mto : objects) {
            outPacket.encode(mto);
        }

        return outPacket;
    }

    public static OutPacket setMapTaggedObjectAnimation(MapTaggedObject mapTaggedObject) {
        return setMapTaggedObjectAnimation(Collections.singleton(mapTaggedObject));
    }

    public static OutPacket setMapTaggedObjectAnimation(Set<MapTaggedObject> mapTaggedObjects) {
        OutPacket outPacket = new OutPacket(OutHeader.SET_MAP_TAGGED_OBJECT_ANIMATION);

        outPacket.encodeInt(mapTaggedObjects.size());

        for (var mto : mapTaggedObjects) {
            outPacket.encodeString(mto.getTag());
            outPacket.encodeInt(mto.getDelay());
        }

        return outPacket;
    }

    public static OutPacket setMapObjectAnimation(MapTaggedObject mapTaggedObject) {
        OutPacket outPacket = new OutPacket(OutHeader.SET_MAP_OBJECT_ANIMATION);

        outPacket.encodeString(mapTaggedObject.getTag());
        outPacket.encodeInt(mapTaggedObject.getDelay());

        return outPacket;
    }

    public static OutPacket setMapObjectVisible(MapTaggedObject mapTaggedObject) {
        OutPacket outPacket = new OutPacket(OutHeader.SET_MAP_OBJECT_VISIBLE);

        outPacket.encodeString(mapTaggedObject.getTag());
        outPacket.encodeInt(mapTaggedObject.isVisible() ? 1 : 0);

        return outPacket;
    }

    public static OutPacket setMapObjectMove(MapTaggedObject mapTaggedObject, Position position) {
        OutPacket outPacket = new OutPacket(OutHeader.SET_MAP_OBJECT_MOVE);

        outPacket.encodeString(mapTaggedObject.getTag());
        outPacket.encodePositionInt(position);
        outPacket.encodeInt(mapTaggedObject.getDelay());

        return outPacket;
    }
}
