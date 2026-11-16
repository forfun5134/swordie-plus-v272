# Hyper Burning Outfit Set Coupon
from net.swordie.ms.client.character.items import GiftBoxes

MAPLE_ADMINISTRATOR = 9010000
HYPER_BURNING_CROWN = 1006056
HYPER_BURNING_ROBE = 1053879
HYPER_BURNING_SWORD = 1703240
OUTFIT = [HYPER_BURNING_CROWN, HYPER_BURNING_ROBE, HYPER_BURNING_SWORD]
DAYS = 30

sm.setSpeakerType(3)
sm.setParam(4)
sm.setInnerOverrideSpeakerTemplateID(MAPLE_ADMINISTRATOR)
text = "Are you sure you want to claim the following rewards? \r\n\r\n"
text += "".join(["#b#i%d:##t%d:#\r\n" % (i, i) for i in OUTFIT])
text += "\r\n#k(These are permanent items with 30-day durational stats.)"
if sm.sendAskYesNo(text):
    if GiftBoxes.openApart(chr, parentID, OUTFIT, DAYS):
        sm.systemMessage("You got your reward! Please check your inventory.")
    else:
        sm.sendSayOkay("You don't have enough space in your inventory to receive the reward.")
