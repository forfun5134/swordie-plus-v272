# 59715 [Stellar Detectives] Pg. 6 - The Perion Predicament - start (lines as in the GMS playthrough, "Stellar
# Detective 2", 13:36 to the end, and "Stellar Detective 3" up to 1:07)
execfile("scripts/quest/_stellar.py")

chase("The diary's sixth page has been restored!", True)
if readDiary():
    diaryMonologue(parentID, 6)
    finishPage(parentID, 16, PAGE_REWARD_EXP)
    closeDiary()
sm.dispose()
