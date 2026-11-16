# Fafnir Weapon Box (execfile'd by each box script)
from net.swordie.ms.client.character.items import GiftBoxes
from net.swordie.ms.client.character.items import SetBoxes

MAPLE_ADMINISTRATOR = 9010000

sm.setSpeakerType(3)
sm.setParam(4)
sm.setInnerOverrideSpeakerTemplateID(MAPLE_ADMINISTRATOR)
box = SetBoxes.get(parentID)
ids = SetBoxes.candidates(chr, box)
if ids.isEmpty():
    sm.sendSayOkay("Your class can't use anything from this box.")
else:
    text = "Select the #bFafnir Weapon#k you'd like to receive.\r\n#b"
    for weapon in ids:
        text += "#L%d# #i%d:# #t%d##l\r\n" % (weapon, weapon, weapon)
    weapon = sm.sendNext(text)
    if ids.contains(weapon):
        if GiftBoxes.openRolled(chr, parentID, weapon, box.stars(), box.grade(), box.days()):
            sm.sendSayOkay("You've obtained an item from the Fafnir Weapon Box. \r\n\r\n#fUI/UIWindow2.img/QuestIcon/4/0#\r\n#b#i%d:# #t%d##k" % (weapon, weapon))
        else:
            sm.sendSayOkay("Please make room in your Equip inventory first.")
