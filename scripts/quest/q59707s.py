# 59707 [Stellar Detectives] Pg. 3 - A Monster Mystery - start
execfile("scripts/quest/_stellar.py")

chase("The diary's third page has been restored!", True)
if readDiary():
    diaryMonologue(parentID, 3)
    finishPage(parentID, 8, PAGE_REWARD_EXP)
    closeDiary()
sm.dispose()
