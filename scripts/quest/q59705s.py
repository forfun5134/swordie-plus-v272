# 59705 [Stellar Detectives] Pg. 2 - Hopping Around Henesys - start
execfile("scripts/quest/_stellar.py")

chase("The notebook's second page has been restored!", True)
if readDiary():
    diaryMonologue(parentID, 2)
    finishPage(parentID, 6, PAGE_REWARD_EXP)
    closeDiary()
sm.dispose()
