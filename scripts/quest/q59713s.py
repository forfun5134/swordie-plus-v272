# 59713 [Stellar Detectives] Pg. 5 - New Partners - start (lines as in the GMS playthrough, "Stellar Detective 2",
# 7:36 to 8:10)
execfile("scripts/quest/_stellar.py")

chase("The diary's fifth page has been restored!", True)
if readDiary():
    diaryMonologue(parentID, 5)
    finishPage(parentID, 14, PAGE_REWARD_EXP)
    closeDiary()
sm.dispose()
