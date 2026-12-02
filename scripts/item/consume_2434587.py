# Piece of Destruction
# 2434587
# Exchanges 15 Pieces of Destruction for a Level 150 Fafnir Weapon of the player's choice. The player's matching weapon(s) is/are recommended first.
from net.swordie.ms.client.character.items import EquipDropFilter
from net.swordie.ms.client.character.items import SetBoxes

def exchangePieces(gear):
    if not sm.hasItem(parentID, 15):
        sm.sendSayOkay(sm.join(["You need #b15 ", sm.formatInlineItem(parentID), "#k to exchange for #b", sm.formatInlineItem(gear), "#k."]))
    elif not sm.canHold(gear):
        sm.sendSayOkay("Please make room in your Equip inventory.")
    else:
        sm.consumeItem(parentID, 15)
        sm.giveItem(gear)

admin = 2007

weapons = SetBoxes.setWeapons("Fafnir")
masterList = [{"ItemID": weapon} for weapon in weapons]

recList = [gear["ItemID"] for gear in masterList if EquipDropFilter.isUsableBy(gear["ItemID"], chr)]

# The Fafnir weapon of the weapon type worn comes first
worn = chr.getEquippedInventory().getItemBySlot(11)
if worn is not None:
    for gear in list(recList):
        if gear // 1000 == worn.getItemId() // 1000:
            recList.remove(gear)
            recList.insert(0, gear)
            break

def chooseWeapon():
    # To use as last option for initial recommendation
    viewAll = len(recList)
    sm.setSpeakerID(admin)
    recString = ["Equipment for your class will be recommended first. #b\r\n"]
    # Construct initial recommendations
    for index, gear in enumerate(recList):
        recString.append(sm.join(["#L", repr(index), "#", sm.formatInlineItem(gear), "#l\r\n"]))
    recString.append("#L{}#View the entire item list.#l\r\n".format(viewAll))
    recSelection = sm.sendNext(sm.join(recString))

    # Look at everything
    if recSelection == viewAll:
        selString = ["Please select the weapon you'd like to receive. #b\r\n"]
        allItems = sm.selectionString("#L{i}##i{ItemID}# #z{ItemID}##l", masterList)
        selString.append(allItems)
        selection = sm.sendNext(sm.join(selString))

        if 0 <= selection < len(masterList):
            exchangePieces(masterList[selection]["ItemID"])
    # Picked recommended gear
    elif 0 <= recSelection < len(recList):
        exchangePieces(recList[recSelection])

if weapons:
    chooseWeapon()
else:
    sm.sendSayOkay("This box can't be opened right now.")
