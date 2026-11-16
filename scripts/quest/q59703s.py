# 59703 [Stellar Detectives] Pg. 1 - The Case of the Curious Croaker - start
execfile("scripts/quest/_stellar.py")

chase("The diary's first page has been restored!", True)
if readDiary():
    diaryMonologue(parentID, 1)
    chase("The diary entry ends there.", True)
    finishPage(parentID, 4, FIRST_PAGE_REWARD_EXP)
    closeDiary()
sm.dispose()
