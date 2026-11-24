package net.swordie.ms.client.character.quest.requirement;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.life.pet.Pet;
import net.swordie.ms.loaders.DatSerializable;

import java.io.IOException;
import java.io.RandomAccessFile;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Each Check.img pet row lists one pet and its alterPet variants. An ordinary pet check accepts any matching
 * summoned pet. A petEquipAll check needs a different summoned pet for each row.
 */
public class QuestPetRequirement implements QuestStartRequirement {

    private final List<Set<Integer>> groups;
    private final int minTameness;
    private final boolean requireAll;

    public QuestPetRequirement() {
        this(List.of(), 0, false);
    }

    public QuestPetRequirement(List<Set<Integer>> groups, int minTameness, boolean requireAll) {
        this.groups = groups.stream().map(Set::copyOf).toList();
        this.minTameness = minTameness;
        this.requireAll = requireAll;
    }

    public List<Set<Integer>> getGroups() {
        return groups;
    }

    public boolean requiresAll() {
        return requireAll;
    }

    @Override
    public boolean hasRequirements(Char chr) {
        if (chr.getPets() == null) {
            return false;
        }
        List<Pet> available = chr.getPets().stream().filter(Objects::nonNull)
                .filter(pet -> (pet.getItem() == null ? 0 : pet.getItem().getTameness()) >= minTameness)
                .distinct().toList();
        if (requireAll) {
            return !groups.isEmpty() && groups.size() <= available.size()
                    && matchesEveryGroup(available, 0, new boolean[available.size()]);
        }
        return available.stream().anyMatch(pet -> groups.isEmpty()
                || groups.stream().anyMatch(group -> group.contains(pet.getTemplateId())));
    }

    private boolean matchesEveryGroup(List<Pet> pets, int groupIndex, boolean[] used) {
        if (groupIndex == groups.size()) {
            return true;
        }
        Set<Integer> ids = groups.get(groupIndex);
        for (int index = 0; index < pets.size(); index++) {
            if (!used[index] && ids.contains(pets.get(index).getTemplateId())) {
                used[index] = true;
                if (matchesEveryGroup(pets, groupIndex + 1, used)) {
                    return true;
                }
                used[index] = false;
            }
        }
        return false;
    }

    @Override
    public void write(RandomAccessFile dos) throws IOException {
        dos.writeBoolean(requireAll);
        dos.writeInt(minTameness);
        dos.writeShort(groups.size());
        for (Set<Integer> group : groups) {
            dos.writeShort(group.size());
            for (int id : group) {
                dos.writeInt(id);
            }
        }
    }

    @Override
    public DatSerializable load(RandomAccessFile dis) throws IOException {
        boolean all = dis.readBoolean();
        int tameness = dis.readInt();
        int groupCount = dis.readUnsignedShort();
        List<Set<Integer>> loaded = new ArrayList<>(groupCount);
        for (int group = 0; group < groupCount; group++) {
            int size = dis.readUnsignedShort();
            Set<Integer> ids = new HashSet<>();
            for (int i = 0; i < size; i++) {
                ids.add(dis.readInt());
            }
            loaded.add(ids);
        }
        return new QuestPetRequirement(loaded, tameness, all);
    }
}
