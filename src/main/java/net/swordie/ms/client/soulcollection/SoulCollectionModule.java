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
     * can't tell the page; every page of the book is taken, BossSoulType or not). A soul the book doesn't take, or one
     * already in it, is left out and kept.
     */
    public static RegisterResult register(Account account, List<Item> souls) {
        List<Item> registered = new ArrayList<>();
        LinkedHashSet<SoulCollectionEntry> changed = new LinkedHashSet<>();
        for (Item soul : souls) {
            SoulCollectionData.Slot slot = soul == null ? null : SoulCollectionData.getSlot(soul.getItemId());
            if (slot == null) {
                continue;
            }
            var entry = getSoulCollectionEntry(account, slot.boss());
            if (entry == null) {
                entry = new SoulCollectionEntry(slot.boss(), 0);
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
        SoulCollectionData.Slot page = SoulCollectionData.getSlotBySoulOption(soulId);
        for (SoulCollectionEntry entry : changed) {
            if (page != null && page.boss() == entry.getBoss() && entry.isComplete()) {
                chr.addSkill(SoulCollectionConstants.getSoulSkillFromSoulID(soulId), 2, 2);
            }
        }
    }

    /** The level of the soul skill a weapon holding this soul gives: 2 once the soul's page is full, else 1. */
    public static int getSoulSkillLevel(Char chr, int soulOptionId) {
        SoulCollectionData.Slot page = SoulCollectionData.getSlotBySoulOption(soulOptionId);
        SoulCollectionEntry entry = page == null ? null : getSoulCollectionEntry(chr.getAccount(), page.boss());
        return entry != null && entry.isComplete() ? 2 : 1;
    }

    /** @return the account's page of that boss (SoulCollectionData), or null before its first soul */
    public static SoulCollectionEntry getSoulCollectionEntry(Account account, int boss) {
        return account.getSoulCollectionEntries().stream().filter(entry -> entry.getBoss() == boss).findFirst().orElse(null);
    }
}
