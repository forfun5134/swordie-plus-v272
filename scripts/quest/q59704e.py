# 59704 [Stellar Detectives] Where's Tutu? - end
execfile("scripts/quest/_stellar.py")

if not allFliersPosted():
    boxSpeaker(CHASE, 5)
    sm.sendSayOkay("You relived the past through the enchanted diary and discovered that fliers about Tutu were posted on signs in Henesys. Maybe posting some fliers of your own there will help shed some light on the situation.")
else:
    chase("I should check the diary for updates!", True)
    sm.completeQuest(parentID)
    sm.setQuestEx(CASE_PROGRESS, "5", "1")
    sm.showClearStageExpWindow(PAGE_REWARD_EXP)
    sm.warp(returnMapOf(LIBRARY_MAP))
sm.dispose()
