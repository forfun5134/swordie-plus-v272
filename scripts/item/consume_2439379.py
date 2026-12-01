# Root Abyss Set Box: permanent Root Abyss armor for the class and a Time-Restricted Fafnir Weapon Box.
from net.swordie.ms.client.character.items import GiftBoxes

MAPLE_ADMINISTRATOR = 9010000
MIN_LEVEL = 150
FAFNIR_WEAPON_BOX = 2439380
HATS = [1003797, 1003798, 1003799, 1003800, 1003801]
TOPS = [1042254, 1042255, 1042256, 1042257, 1042258]
BOTTOMS = [1062165, 1062166, 1062167, 1062168, 1062169]

sm.setSpeakerType(3)
sm.setParam(4)
sm.setInnerOverrideSpeakerTemplateID(MAPLE_ADMINISTRATOR)
equip_class = GiftBoxes.EquipClass.of(chr.getJob())
pieces = GiftBoxes.classPieces(chr.getJob(), [HATS, TOPS, BOTTOMS])
if chr.getLevel() < MIN_LEVEL:
    sm.sendSayOkay("You must be #bLv. 150#k or higher to open this box.")
elif equip_class is None or pieces.size() < 3:
    sm.sendSayOkay("Your job can't use the Root Abyss Set.")
else:
    items = list(pieces) + [FAFNIR_WEAPON_BOX]
    question = "Do you want to receive the #bRoot Abyss Set (%s)#k?\r\n\r\n#b" % equip_class.getName()
    question += "\r\n".join(["#i%d:# #t%d#" % (i, i) for i in items])
    if sm.sendAskYesNo(question):
        if not GiftBoxes.open(chr, parentID, items, [0, 0, 0, 0], None, 0):
            sm.sendSayOkay("Please make room in your Equip and Use inventories first.")
