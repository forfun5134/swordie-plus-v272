# 59720 [Stellar Detectives] Pg. 8 - Pursuing the Pirates - start: diary page, Day 8 (text in _stellar_pages_p3.py;
# GMS playthrough, "Stellar Detective 4", 0:30 to 0:51)
execfile("scripts/quest/_stellar.py")

chase("The diary's eighth page has been restored!", True)
if readDiary():
    diaryMonologue(parentID, 8)
    finishPage(parentID, 21, PAGE_REWARD_EXP)
    closeDiary()
sm.dispose()
