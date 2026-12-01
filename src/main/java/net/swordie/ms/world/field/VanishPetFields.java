package net.swordie.ms.world.field;

import net.swordie.ms.loaders.DataTable;

import java.util.HashSet;
import java.util.Set;

/**
 * Maps whose Map.wz info has vanishPet = 1 (resources/data/vanish-pet-fields.tsv): active pets aren't summoned into
 * them and return on the next map. The client keeps a pet it was sent there running (auto-buffs into a map that blocks
 * skills, holding its request lock), so the server doesn't send it.
 */
public final class VanishPetFields {

    private static volatile Set<Integer> fields;

    private VanishPetFields() {
    }

    public static boolean vanishesPets(int fieldId) {
        Set<Integer> f = fields;
        if (f == null) {
            f = new HashSet<>();
            for (DataTable.Row r : DataTable.read("vanish-pet-fields").rows()) {
                f.add(r.i("field"));
            }
            fields = f;
        }
        return f.contains(fieldId);
    }

    public static boolean vanishesPets(Field field) {
        return field != null && vanishesPets(field.getId());
    }
}
