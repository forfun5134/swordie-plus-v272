# Lv. 30 Equipment Box (Tera Burning gift): a weapon and an armor set for the class
from net.swordie.ms.client.character.items import ClassEquipmentBoxes

MAPLE_ADMINISTRATOR = 9010000
MIN_LEVEL = 30

sm.setSpeakerType(4)
sm.setSpeakerID(MAPLE_ADMINISTRATOR)
items = ClassEquipmentBoxes.contents(chr, parentID)
if chr.getLevel() < MIN_LEVEL:
    sm.sendSayOkay("This box can be opened from #e#bLv. 30#n#k. It holds a weapon and an armor set for your class.")
elif items.isEmpty():
    sm.sendSayOkay("There's no equipment in this box for your class.")
elif sm.giveBoxItems(items, 0):
    chr.consumeItem(parentID, 1, False)
    sm.sendSayOkay("You got a weapon and an armor set for your class!")
else:
    sm.sendSayOkay("You need #b%d#k free slots in your Equip inventory to open this box." % items.size())
