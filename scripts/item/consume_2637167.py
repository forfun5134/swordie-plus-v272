# Abyss Hunter Ring Coupon
from net.swordie.ms.client.character.items import GiftBoxes

MAPLE_ADMINISTRATOR = 9010000
ABYSS_HUNTER_RING = 1114327

sm.setSpeakerType(3)
sm.setParam(4)
sm.setInnerOverrideSpeakerTemplateID(MAPLE_ADMINISTRATOR)
if sm.sendAskYesNo("Do you want to claim #b#e#i%d:# #t%d:##k#n now?\r\n\r\n#r* Obtained items can only be transferred between your characters within the world 1 time" % (ABYSS_HUNTER_RING, ABYSS_HUNTER_RING)):
    if GiftBoxes.open(chr, parentID, [ABYSS_HUNTER_RING], [0], None, 0):
        sm.sendSayOkay("I've given you the item. Try checking your inventory.")
    else:
        sm.sendSayOkay("You don't have enough space in your Equip inventory to receive the reward.")
