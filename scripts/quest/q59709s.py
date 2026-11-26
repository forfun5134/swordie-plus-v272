# 59709 [Stellar Detectives] Pg. 4 - Lost Animals - start (lines as in the GMS playthrough)
execfile("scripts/quest/_stellar.py")

chase("The diary's fourth page has been restored!", True)
if readDiary():
    diaryMonologue(parentID, 4)
    finishPage(parentID, 10, PAGE_REWARD_EXP)
    closeDiary()
sm.dispose()
