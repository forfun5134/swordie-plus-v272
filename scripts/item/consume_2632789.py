# Eternal Flame Ring Coupon
from net.swordie.ms.client.character.items import GiftBoxes

MAPLE_ADMINISTRATOR = 9010000
ETERNAL_FLAME_RING = 1114324

sm.setSpeakerType(4)
sm.setSpeakerID(MAPLE_ADMINISTRATOR)
sm.setParam(4)
sm.setInnerOverrideSpeakerTemplateID(MAPLE_ADMINISTRATOR)
if sm.sendAskYesNo("Would you like to use the #b#e#i%d:# #t%d:##k#n right now?" % (parentID, parentID)):
    sm.setSpeakerType(3)
    sm.setSpeakerID(0)
    if GiftBoxes.openRolled(chr, parentID, ETERNAL_FLAME_RING, 0, "Unique", 0):
        sm.sendSayOkay("I've given you the #b#i%d:# #t%d:##k!" % (ETERNAL_FLAME_RING, ETERNAL_FLAME_RING))
    else:
        sm.sendSayOkay("You don't have enough space in your Equip inventory to receive the reward.")
