# Arcane Umbra Weapon Box
# 2633914
# Produces an Arcane Umbra weapon of the player's choice. The player's matching weapon(s) is/are recommended first.
from net.swordie.ms.client.character.items import EquipDropFilter
from net.swordie.ms.client.character.items import SetBoxes

def openBox(gear):
    if sm.canHold(gear):
        sm.consumeItem()
        sm.giveItem(gear)
    else:
        sm.sendSayOkay("Please make room in your Equip inventory.")

admin = 2007

weapons = SetBoxes.setWeapons("Arcane Umbra")
masterList = [{"ItemID": weapon} for weapon in weapons]

recList = [gear["ItemID"] for gear in masterList if EquipDropFilter.isUsableBy(gear["ItemID"], chr)]
masterList.append({"ItemID": 4310217}) # Essence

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
            openBox(masterList[selection]["ItemID"])
    # Picked recommended gear
    elif 0 <= recSelection < len(recList):
        openBox(recList[recSelection])

if weapons:
    chooseWeapon()
else:
    sm.sendSayOkay("This box can't be opened right now.")
