package net.swordie.ms.client.character.items;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.enums.WeaponType;
import net.swordie.ms.loaders.DataTable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntPredicate;
import java.util.function.Supplier;

/** Boxes holding a weapon and an armor set for the opener's class (resources/data/class-equipment-boxes.tsv). */
public final class ClassEquipmentBoxes {

    record Box(List<Integer> weapons, List<List<Integer>> armorSets) {
    }

    private static final Supplier<Map<Integer, Box>> BOXES = DataTable.cached("class-equipment-boxes", t -> {
        Map<Integer, Box> boxes = new HashMap<>();
        for (DataTable.Row r : t.rows()) {
            Box box = boxes.computeIfAbsent(r.i("box"), id -> new Box(new ArrayList<>(), new ArrayList<>()));
            List<Integer> items = Arrays.stream(r.ints("items")).boxed().toList();
            switch (r.str("part").trim()) {
                case "weapon" -> box.weapons().addAll(items);
                case "armor" -> box.armorSets().add(items);
                default -> throw new IllegalArgumentException("class-equipment-boxes line " + r.line() + ": part "
                        + r.str("part"));
            }
        }
        return Map.copyOf(boxes);
    });

    private ClassEquipmentBoxes() {
    }

    /** @return the items the box gives this character (empty when it isn't such a box) */
    public static List<Integer> contents(Char chr, int boxId) {
        Box box = BOXES.get().get(boxId);
        if (box == null) {
            return List.of();
        }
        return pick(box, id -> EquipDropFilter.isUsableBy(id, chr), chr.getWeaponType());
    }

    /** The first weapon the class can use (one of the type it holds first), and the first armor set it can wear whole. */
    static List<Integer> pick(Box box, IntPredicate usable, WeaponType held) {
        List<Integer> out = new ArrayList<>();
        List<Integer> weapons = box.weapons().stream().filter(usable::test).toList();
        weapons.stream().filter(id -> held != null && ItemConstants.getWeaponType(id) == held).findFirst()
                .or(() -> weapons.stream().findFirst()).ifPresent(out::add);
        box.armorSets().stream().filter(set -> set.stream().allMatch(usable::test)).findFirst().ifPresent(out::addAll);
        return out;
    }
}
