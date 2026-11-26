# 59754 [Stellar Detectives] Pg. 14 - The Dragon's Dirge - start (lines as in the GMS playthrough, "Stellar Detective 6",
# 7:24 to 7:48)
execfile("scripts/quest/_stellar.py")

chase("The diary's fourteenth page has been restored!", True)
if readDiary():
    diaryMonologue(parentID, 14)
    finishPage(parentID, 55, PAGE_REWARD_EXP)
    closeDiary()
sm.dispose()
