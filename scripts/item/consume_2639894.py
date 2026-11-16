# Beyond Burning Title Coupon (stats for 60 days, Lv. 270+ after A Divine Power)
from net.swordie.ms.client.character.items import GiftBoxes

TITLE = 3700807
MIN_LEVEL = 270
A_DIVINE_POWER = 1484
TITLE_DAYS = 60

sm.setSpeakerID(9010000)
if chr.getLevel() < MIN_LEVEL or not sm.hasQuestCompleted(A_DIVINE_POWER):
    sm.sendSayOkay("#t%d:# can only be used by characters #b#eLv. 270#n#k or above who have completed the quest #b#eA Divine Power#n#k." % parentID)
elif not GiftBoxes.open(chr, parentID, [TITLE], [0], None, TITLE_DAYS):
    sm.sendSayOkay("You don't have enough space in your Setup inventory to receive the reward.")
