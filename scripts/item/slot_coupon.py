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
else:
    tab = SlotCoupons.tabName(parentID)
    if SlotCoupons.isFull(chr, parentID):
        sm.sendSayOkay("Your %s tab is already as big as it gets." % tab)
    elif sm.sendAskYesNo("You can expand your %s tab by %d slots if you use the #t%d+#. Are you ready for more space?" % (tab, slots, parentID)):
        if SlotCoupons.use(chr, parentID):
            chr.write(UserPacket.effect(Effect.gainQuestItem(parentID, -1)))
            sm.sendSay("Your %s tab just got %d slots bigger." % (tab, slots))
