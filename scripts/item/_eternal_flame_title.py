# Eternal Flame Title Coupon (execfile'd by each coupon script)
from net.swordie.ms.client.character.items import GiftBoxes

MAPLE_ADMINISTRATOR = 9010000
ETERNAL_FLAME = 3700713
MIN_LEVEL = 200
FIFTH_JOB_RECORD_OF_POWER = 1465
A_GREATER_POWER = 1466
TITLE_DAYS = 60

sm.setSpeakerType(3)
sm.setParam(4)
sm.setInnerOverrideSpeakerTemplateID(MAPLE_ADMINISTRATOR)
if chr.getLevel() < MIN_LEVEL:
    sm.sendSayOkay("#t%d:# can only be opened by characters who have reached #b#eLv. 200#n#k, undergone the #b#e5th Job Advancement#n#k, and completed the quest #b#eA Greater Power#n#k." % parentID)
elif not sm.hasQuestCompleted(FIFTH_JOB_RECORD_OF_POWER) or not sm.hasQuestCompleted(A_GREATER_POWER):
    sm.sendSayOkay("#t%d:# can only be opened by characters who have undergone the #b#e5th Job Advancement#n#k and completed the quest #b#eA Greater Power#n#k." % parentID)
elif sm.sendAskYesNo("Are you sure you want to claim the #b#e#i%d:# #t%d:##n#k title?\r\n\r\n #r* The title is untradable.\r\n #r* The stats expire 60 days after claiming the title." % (ETERNAL_FLAME, ETERNAL_FLAME)):
    if GiftBoxes.open(chr, parentID, [ETERNAL_FLAME], [0], None, TITLE_DAYS):
        sm.sendSayOkay("You've been given a gift.\r\nYour #r#eblazing passion#k#n is far from burning out.\r\nI continue to expect great things from you!")
    else:
        sm.sendSayOkay("You don't have enough free slots in your Setup inventory to receive the reward.")
