package net.swordie.ms.client.soulcollection;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.items.BodyPart;
import net.swordie.ms.client.character.items.Equip;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.constants.SoulCollectionConstants;
import net.swordie.ms.loaders.SoulCollectionData;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

/**
 * Created on 02/07/2021.
 *
 * @author Asura
 */
public class SoulCollectionModule {

    /** What one register request did: the souls that went in (to be used up) and the pages they changed. */
    public record RegisterResult(List<Item> registered, List<SoulCollectionEntry> changed) {
        public List<Integer> registeredItemIds() {
            return registered.stream().map(Item::getItemId).toList();
        }
    }

    /**
     * Puts each soul in its own boss's page (SoulCollectionData: every boss has the same soul kinds, so the kind
     * can't tell the page). A soul the book doesn't take, or one already in it, is left out and kept.
     */
    public static RegisterResult register(Account account, List<Item> souls) {
        List<Item> registered = new ArrayList<>();
        LinkedHashSet<SoulCollectionEntry> changed = new LinkedHashSet<>();
        for (Item soul : souls) {
            SoulCollectionData.Slot slot = soul == null ? null : SoulCollectionData.getSlot(soul.getItemId());
            BossSoulType type = slot == null ? null : BossSoulType.getByVal(slot.boss());
            if (type == null) {
                continue;
            }
            var entry = getSoulCollectionEntryByBossSoulType(account, type);
            if (entry == null) {
                entry = new SoulCollectionEntry(type, 0);
                account.getSoulCollectionEntries().add(entry);
            }
            if ((entry.getFlag() & slot.bit()) != 0) {
                continue;
            }
            entry.setFlag(entry.getFlag() | slot.bit());
            registered.add(soul);
            changed.add(entry);
        }
        return new RegisterResult(registered, new ArrayList<>(changed));
    }

    /**
     * Registers the souls, uses them up and answers with one result. Always answers: the window waits for it ("The
     * requested task is in progress"), and an empty result makes the client say that nothing was registered.
     */
    public static void registerAndAnswer(Char chr, List<Item> souls) {
        var result = register(chr.getAccount(), souls);
        result.registered().forEach(chr::consumeItem);
        chr.write(WvsContext.changeSoulCollectionResult(result.changed(), result.registeredItemIds()));
        refreshWeaponSoulSkill(chr, result.changed());
        chr.dispose();
    }

    /** A page that just became full makes the equipped weapon's soul skill (of that boss) level 2 at once. */
    private static void refreshWeaponSoulSkill(Char chr, List<SoulCollectionEntry> changed) {
        if (!(chr.getEquippedItemByBodyPart(BodyPart.Weapon) instanceof Equip weapon) || weapon.getSoulOptionId() <= 0) {
            return;
        }
        int soulId = weapon.getSoulOptionId();
        BossSoulType type = SoulCollectionConstants.getBossSoulTypeBySoulId(soulId);
        for (SoulCollectionEntry entry : changed) {
            if (type != null && type.equals(entry.getBossSoul()) && entry.isComplete()) {
                chr.addSkill(SoulCollectionConstants.getSoulSkillFromSoulID(soulId), 2, 2);
            }
        }
    }

    public static int getSoulSkillLevelBySoulType(Char chr, BossSoulType type) {
        if (type == null) {
            return 1;
        }

        var acc = chr.getAccount();
        var entry = getSoulCollectionEntryByBossSoulType(acc, type);
        if (entry == null) {
            return 1;
        }

        return entry.isComplete() ? 2 : 1;
    }

    public static SoulCollectionEntry getSoulCollectionEntryByBossSoulType(Account account, BossSoulType type) {
        return account.getSoulCollectionEntries().stream().filter(entry -> entry.getBossSoul().equals(type)).findFirst().orElse(null);
    }
}
