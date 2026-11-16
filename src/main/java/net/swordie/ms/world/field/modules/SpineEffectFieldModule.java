package net.swordie.ms.world.field.modules;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.MapLoadable;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.world.field.MapTaggedObject;
import net.swordie.ms.world.field.SpineEffect;

import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/** The spine effects and tag states a map's entry sends, in GMS order (resources/data/spine-effects.tsv). */
public class SpineEffectFieldModule {

    private static final int SHOWN = 255;

    private record Row(SpineEffect.Layer layer, String tag, int alpha, int durationMs) {

        OutPacket packet() {
            return switch (layer) {
                case Back -> FieldPacket.setSpineBackEffect(SpineEffect.alpha(tag, alpha, durationMs));
                case Object -> FieldPacket.setSpineObjectEffect(SpineEffect.alpha(tag, alpha, durationMs));
                case Tag -> MapLoadable.setMapTaggedObjectSmoothVisible(
                        new MapTaggedObject(tag, alpha == SHOWN, 0, durationMs));
                case TagState -> MapLoadable.tagState(tag, alpha == SHOWN, durationMs);
                case Fade -> FieldPacket.fadeObjectInfo(tag, durationMs > 0, alpha == SHOWN);
            };
        }
    }

    private static final Supplier<Map<Integer, List<Row>>> ROWS = DataTable.cached("spine-effects", t -> t.rows().stream()
            .collect(Collectors.groupingBy(r -> r.i("field"),
                    Collectors.mapping(r -> new Row(SpineEffect.Layer.valueOf(r.str("layer").trim()),
                            r.str("tag").trim(), r.i("alpha"), r.i("duration_ms")), Collectors.toList()))));

    private SpineEffectFieldModule() {
    }

    public static void onEnter(Char chr, int fieldId) {
        for (Row row : ROWS.get().getOrDefault(fieldId, List.of())) {
            chr.write(row.packet());
        }
    }
}
