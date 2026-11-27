# 59715 [Stellar Detectives] Pg. 6 - The Perion Predicament - start (lines as on GMS)
execfile("scripts/quest/_stellar.py")

chase("The diary's sixth page has been restored!", True)
if readDiary():
    diaryMonologue(parentID, 6)
    finishPage(parentID, 16, PAGE_REWARD_EXP)
    closeDiary()
sm.dispose()
