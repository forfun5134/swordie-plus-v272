# Slot coupons for an inventory tab or the Storage Room (SlotCoupons). Started by the item use handler with the item as parentID.
from net.swordie.ms.client.character.items import SlotCoupons
from net.swordie.ms.connection.packet import Effect, UserPacket

sm.setSpeakerID(9010000)
slots = SlotCoupons.slots(parentID)
if SlotCoupons.isStorage(parentID):
    if SlotCoupons.isFull(chr, parentID):
        sm.sendSayOkay("Your Storage Room is already as big as it gets.")
    elif sm.sendAskYesNo("Use this item to add %d more Storage Room slot(s). Do you want to add them now?" % slots):
        if SlotCoupons.use(chr, parentID):
            chr.write(UserPacket.effect(Effect.gainQuestItem(parentID, -1)))
            sm.sendSayOkay("Your Storage Room has expanded to %d slots." % slots)
elif SlotCoupons.isSelect(parentID):
    # Max Slot Selector Coupon: the player picks the tab (Item.wz spec/npc 9010000 speaks)
    tabs = list(SlotCoupons.selectableTabs(chr))
    names = {"EQUIP": "Equip", "CONSUME": "Use", "INSTALL": "Set-up", "ETC": "Etc"}
    if not tabs:
        sm.sendSayOkay("All of your tabs are already as big as they get.")
    else:
        text = "Which tab do you want to expand%s?\r\n" % (" to its maximum" if slots == 0 else " by %d slots" % slots)
        for i in range(len(tabs)):
            text += "\r\n#L%d# #b%s (%d slots)#k#l" % (i, names[tabs[i].name()], chr.getInventoryByType(tabs[i]).getSlots())
        choice = sm.sendNext(text)
        if 0 <= choice < len(tabs):
            tab = tabs[choice]
            name = names[tab.name()]
            if sm.sendAskYesNo("Use the #t%d# on your %s tab?" % (parentID, name)):
                if SlotCoupons.useOn(chr, parentID, tab):
                    chr.write(UserPacket.effect(Effect.gainQuestItem(parentID, -1)))
                    sm.sendSayOkay("Your %s tab now has %d slots." % (name, chr.getInventoryByType(tab).getSlots()))
                else:
                    sm.sendSayOkay("Your %s tab is already as big as it gets." % name)
else:
    tab = SlotCoupons.tabName(parentID)
    if SlotCoupons.isFull(chr, parentID):
        sm.sendSayOkay("Your %s tab is already as big as it gets." % tab)
    elif sm.sendAskYesNo("You can expand your %s tab by %d slots if you use the #t%d+#. Are you ready for more space?" % (tab, slots, parentID)):
        if SlotCoupons.use(chr, parentID):
            chr.write(UserPacket.effect(Effect.gainQuestItem(parentID, -1)))
            sm.sendSay("Your %s tab just got %d slots bigger." % (tab, slots))
