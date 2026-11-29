# Selective 8-slot Coupon
from net.swordie.ms.client.character.items import SlotCoupons
from net.swordie.ms.enums import InvType

TEENY_WHITE_MONKEY = 9000389
SLOTS = 8
THINK_ABOUT_IT = 5
TABS = [(InvType.EQUIP, "Equip"), (InvType.CONSUME, "Use"), (InvType.INSTALL, "Set-up"), (InvType.ETC, "Etc")]

sm.setSpeakerType(4)
sm.setSpeakerID(TEENY_WHITE_MONKEY)
if sm.getQuantityOfItem(parentID) <= 1 or sm.sendAskYesNo("You already have multiple Selective 8-slot Coupons. The first one will be used, regardless of duration. Are you sure you want to use it?"):
    text = "The Slot Coupon can add #b#e8 slots#n#k to the tab of your choice. Which tab do you want to expand?\r\n"
    for i in range(len(TABS)):
        text += "\r\n#L%d# #e#b%s slots!#n#k#l" % (i, TABS[i][1])
    text += "\r\n\r\n#L%d# #eLet me think about it some more.#n#l" % THINK_ABOUT_IT
    choice = sm.sendNext(text)
    if 0 <= choice < len(TABS):
        invType, name = TABS[choice]
        if sm.sendAskYesNo("Your %s inventory can be expanded by %d slots. Are you sure you want to add slots to the %s inventory?" % (name, SLOTS, name)):
            if SlotCoupons.useOn(chr, parentID, invType, SLOTS):
                sm.showQuestItemEffect(parentID, -1)
                sm.sendNext("Success! Your %s tab has been expanded to %d slots." % (name, chr.getInventoryByType(invType).getSlots()))
            else:
                sm.sendSayOkay("Your %s tab is already as big as it gets." % name)
