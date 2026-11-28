# 59754 [Stellar Detectives] Pg. 14 - The Dragon's Dirge - start (lines as on GMS)
execfile("scripts/quest/_stellar.py")

chase("The diary's fourteenth page has been restored!", True)
if readDiary():
    diaryMonologue(parentID, 14)
    finishPage(parentID, 55, PAGE_REWARD_EXP)
    closeDiary()
sm.dispose()
