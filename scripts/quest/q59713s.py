# 59713 [Stellar Detectives] Pg. 5 - New Partners - start (lines as on GMS)
execfile("scripts/quest/_stellar.py")

chase("The diary's fifth page has been restored!", True)
if readDiary():
    diaryMonologue(parentID, 5)
    finishPage(parentID, 14, PAGE_REWARD_EXP)
    closeDiary()
sm.dispose()
