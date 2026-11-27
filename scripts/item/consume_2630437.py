# Arcane Symbol Selector Coupon
# 2630437
# An Arcane Symbol of an area the character's level has reached: combined into the worn one, or as items.

from net.swordie.ms.enums import InvType

recordOfPower = 1465
mapleAdmin = 9010000
menuParam = 4
combine = 1
symbols = [
    (1712006, 235), # Arcane Symbol: Esfera
    (1712005, 230), # Arcane Symbol: Morass
    (1712004, 225), # Arcane Symbol: Arcana
    (1712003, 220), # Arcane Symbol: Lachelein
    (1712002, 210), # Arcane Symbol: Chu Chu Island
    (1712001, 200), # Arcane Symbol: Vanishing Journey
]


def menuSpeaker():
    sm.setSpeakerType(3)
    sm.setParam(menuParam)
    sm.setInnerOverrideSpeakerTemplateID(mapleAdmin)


def adminSpeaker():
    sm.setSpeakerType(4)
    sm.setSpeakerID(mapleAdmin)
    sm.setParam(0)


def combineWithWorn(symbol):
    owned = sm.getQuantityOfItem(parentID)
    need = sm.getSymbolGrowthToMax(symbol)
    if need == 0:
        adminSpeaker()
        sm.sendSayOkay("There are no Arcane Symbols that can be enhanced. \r\n"
                       "Please check if there are Symbols currently equipped, or if the maximum value has already been reached.")
        return
    most = min(owned, need)
    menuSpeaker()
    count = sm.sendAskNumber("\r\nI see that #b#i%d:# #t%d:##k you have there. It looks like you have #b%d#k of them. "
                             "How many would you like to #b#euse to enhance a currently equipped Symbol#n#k?\r\n"
                             "#r(Number of Symbols required for max enhancement: #e%d#n)" % (parentID, parentID, owned, need),
                             most, 1, most)
    adminSpeaker()
    if not sm.sendAskYesNo("Are you sure you want to combine #b#i%d:# #t%d:# %d#k with the currently equipped Symbols?"
                           % (symbol, symbol, count)):
        return
    if sm.combineIntoWornSymbol(symbol, count):
        sm.consumeItem(parentID, count)
        sm.sendSayOkay("Combined #e#b%d#k#n with the currently equipped #e#t%d##n#k." % (count, symbol))


def receiveItems(symbol):
    selectorCount = sm.getQuantityOfItem(parentID)
    equipSlots = sm.getEmptyInventorySlots(InvType.EQUIP)
    adminSpeaker()
    if equipSlots <= 0:
        sm.sendSayOkay("Please make some room in your Equip inventory.")
        return
    symbolCap = min(selectorCount, equipSlots)
    quantity = sm.sendAskNumber("You can get up to #r" + str(symbolCap) + "#k #i" + str(symbol) + "# #b#z" + str(symbol) + "##k. "
    "How many would you like to trade in? \r\n"
    "(#i" + str(parentID) + "# #b#t" + str(parentID) + "##k in your possession: #r" + str(selectorCount) + "#k)\r\n", 1, 1, symbolCap)
    sm.consumeItem(parentID, quantity)
    for trade in range(quantity):
        sm.giveItem(symbol)


def useAll(symbol):
    # One dialog for the whole stack: fill the worn symbol, then hand out what the Equip tab can hold.
    owned = sm.getQuantityOfItem(parentID)
    need = sm.getSymbolGrowthToMax(symbol)
    combined = min(owned, need) if need > 0 else 0
    if combined > 0 and sm.combineIntoWornSymbol(symbol, combined):
        sm.consumeItem(parentID, combined)
    else:
        combined = 0
    left = owned - combined
    given = min(left, sm.getEmptyInventorySlots(InvType.EQUIP))
    if given > 0:
        sm.consumeItem(parentID, given)
        for i in range(given):
            sm.giveItem(symbol)
    left -= given
    adminSpeaker()
    text = ""
    if combined > 0:
        text += "Combined #b%d#k with the equipped #t%d#.\r\n" % (combined, symbol)
    if given > 0:
        text += "Received #b%d#k #t%d#.\r\n" % (given, symbol)
    if left > 0:
        text += "You have #r%d#k coupons left; make room in your Equip tab and use them again." % left
    if not text:
        text = "There is nothing to use right now."
    sm.sendSayOkay(text)


adminSpeaker()
if chr.getLevel() < 200 or not sm.hasQuestCompleted(recordOfPower):
    sm.sendSayOkay("This item can only be used by characters who have reached Level #r200#k "
    "and completed the #b5th Job Advancement#k.")
else:
    text = "Please select the #bArcane Symbol#k you'd like!\r\n"
    for index, (symbol, level) in enumerate(symbols):
        if chr.getLevel() >= level:
            text += "\r\n#L%d# #b#i%d:# #t%d:# #k#l" % (index, symbol, symbol)
    selection = sm.sendNext(text)
    if 0 <= selection < len(symbols) and chr.getLevel() >= symbols[selection][1]:
        symbol = symbols[selection][0]
        menuSpeaker()
        choice = sm.sendNext("\r\nDo you want to claim the selected #b#i%d:# #t%d:##k item?\r\n"
                             "#L2# #e#bUse all %d coupons at once#n#k#l\r\n"
                             "#L1# #e#bCombine with Equipped Symbol#n#k#l\r\n"
                             "#L0# #b#eReceive Equipment Item in Inventory#n#k#l"
                             % (symbol, symbol, sm.getQuantityOfItem(parentID)))
        if choice == 2:
            useAll(symbol)
        elif choice == combine:
            combineWithWorn(symbol)
        else:
            receiveItems(symbol)
