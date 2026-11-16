# Arcane and Sacred Symbol coupons (execfile'd by each coupon script with SYMBOL set): the Maple Administrator menu
from net.swordie.ms.client.character import SymbolAutoMergeModule

ADMINISTRATOR = 9010000
MENU_PARAM = 4
RECEIVE = 0
COMBINE_ONE = 1
COMBINE_ALL = 2

MENU = ("\r\nI see that #b#i%d:# #t%d:##k you have there. #bx%d#k .\r\n\r\n\r\n"
        "#L2# #e#bCombine all Symbols in inventory with equipped Symbols#n#k#l\r\n"
        "#L1# #e#bCombine with Equipped Symbol#n#k#l\r\n"
        "#L0# #b#eReceive Equipment Item in Inventory#n#k#l")
CONFIRM = "\r\n#b#i%d:# #t%d:##k #b x%d#k\r\nAre you sure you want to combine Symbols?"


def speak():
    sm.setSpeakerType(3)
    sm.setParam(MENU_PARAM)
    sm.setColor(0)
    sm.setInnerOverrideSpeakerTemplateID(ADMINISTRATOR)


def use_coupons(count, combine):
    given = 0
    for i in range(count):
        if not sm.hasItem(parentID):
            return given
        if not sm.canHold(SYMBOL):
            break
        if combine:
            SymbolAutoMergeModule.combineCoupon(chr, SYMBOL)
        else:
            chr.addItemToInventory(SYMBOL, 1)
        sm.consumeItem(parentID, 1)
        given += 1
    if given == 0:
        sm.chat("You need a free slot in your EQUIP inventory.")
    return given


owned = sm.getQuantityOfItem(parentID)
speak()
choice = sm.sendNext(MENU % (parentID, parentID, owned))
if choice == RECEIVE:
    use_coupons(owned, False)
elif choice == COMBINE_ONE or choice == COMBINE_ALL:
    count = 1 if choice == COMBINE_ONE else owned
    speak()
    if sm.sendAskYesNo(CONFIRM % (parentID, parentID, count)):
        use_coupons(count, True)
sm.dispose()
