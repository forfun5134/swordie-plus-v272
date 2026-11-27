# Sacred Symbol Selector Coupon: a Sacred Symbol of an area whose story the character has finished, combined into the
# worn one or as an item.
from net.swordie.ms.enums import InvType

AREAS = [
    (1713000, 39818),  # Cernium
    (1713001, 38121),  # Hotel Arcus
    (1713002, 38320),  # Odium
    (1713003, 38405),  # Shangri-La
    (1713004, 38654),  # Arteria
    (1713005, 38703),  # Carcion
]
ADMINISTRATOR = 9010000
MENU_PARAM = 4
COMBINE = 1


def menu_speaker():
    sm.setSpeakerType(3)
    sm.setParam(MENU_PARAM)
    sm.setInnerOverrideSpeakerTemplateID(ADMINISTRATOR)


def admin_speaker():
    sm.setSpeakerType(4)
    sm.setSpeakerID(ADMINISTRATOR)
    sm.setParam(0)


def combine_with_worn(symbol):
    owned = sm.getQuantityOfItem(parentID)
    need = sm.getSymbolGrowthToMax(symbol)
    if need == 0:
        admin_speaker()
        sm.sendSayOkay("There are no Sacred Symbols that can be enhanced. \r\n"
                       "Please check if there are Symbols currently equipped, or if the maximum value has already been reached.")
        return
    most = min(owned, need)
    menu_speaker()
    count = sm.sendAskNumber("\r\nI see that #b#i%d:# #t%d:##k you have there. It looks like you have #b%d#k of them. "
                             "How many would you like to #b#euse to enhance a currently equipped Symbol#n#k?\r\n"
                             "#r(Number of Symbols required for max enhancement: #e%d#n)" % (parentID, parentID, owned, need),
                             most, 1, most)
    admin_speaker()
    if not sm.sendAskYesNo("Are you sure you want to combine #b#i%d:# #t%d:# %d#k with the currently equipped Symbols?"
                           % (symbol, symbol, count)):
        return
    if sm.combineIntoWornSymbol(symbol, count):
        sm.consumeItem(parentID, count)
        sm.sendSayOkay("Combined #e#b%d#k#n with the currently equipped #e#t%d##n#k." % (count, symbol))


def receive_item(symbol):
    admin_speaker()
    if not sm.canHold(symbol):
        sm.sendSayOkay("Please make room in your Equip inventory first.")
    else:
        sm.consumeItem(parentID)
        sm.giveItem(symbol)


def use_all(symbol):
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
    admin_speaker()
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


qm = chr.getQuestManager()
done = [(i, symbol) for i, (symbol, quest) in enumerate(AREAS) if qm.hasQuestCompleted(quest)]
menu_speaker()
if not done:
    admin_speaker()
    sm.sendSayOkay("You haven't finished the story of any area with a Sacred Symbol yet.")
else:
    text = "Please select the #bSacred Symbol#k you'd like!\r\n"
    for i, symbol in done:
        text += "\r\n#L%d# #b#i%d:# #t%d:# #k#l" % (i, symbol, symbol)
    selection = sm.sendNext(text)
    chosen = [symbol for i, symbol in done if i == selection]
    if chosen:
        symbol = chosen[0]
        menu_speaker()
        choice = sm.sendNext("\r\nDo you want to claim the #b#i%d:# #t%d:##k you selected right now?\r\n"
                             "#L2# #e#bUse all %d coupons at once#n#k#l\r\n"
                             "#L1# #e#bCombine with Equipped Symbol#n#k#l\r\n"
                             "#L0# #b#eReceive Equipment Item in Inventory#n#k#l"
                             % (symbol, symbol, sm.getQuantityOfItem(parentID)))
        if choice == 2:
            use_all(symbol)
        elif choice == COMBINE:
            combine_with_worn(symbol)
        else:
            receive_item(symbol)
