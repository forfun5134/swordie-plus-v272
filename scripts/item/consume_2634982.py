# Infinite Flame Title Coupon: the Hyper Burning title.
from net.swordie.ms.client.character.items import GiftBoxes

TITLE = 3700712
MIN_LEVEL = 240
FIFTH_JOB_RECORD_OF_POWER = 1465
A_GREATER_POWER = 1466

sm.setSpeakerID(9010000)
if chr.getLevel() < MIN_LEVEL:
    sm.sendSayOkay("#t%d:# can only be opened by characters who have reached #b#eLv. 240#n#k, "
                   "completed the #b#e5th Job Advancement#n#k, and completed the quest #b#eA Greater Power#n#k." % parentID)
elif not sm.hasQuestCompleted(FIFTH_JOB_RECORD_OF_POWER) or not sm.hasQuestCompleted(A_GREATER_POWER):
    sm.sendSayOkay("#t%d:# can only be opened by characters who have completed the #b#e5th Job Advancement#n#k "
                   "and the quest #b#eA Greater Power#n#k." % parentID)
elif not GiftBoxes.open(chr, parentID, [TITLE], [0], None, 60):
    sm.sendSayOkay("You don't have enough free slots in your Setup inventory to receive the reward.")
