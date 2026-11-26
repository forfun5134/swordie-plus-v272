# 59717 [Stellar Detectives] Pg. 7 - Jett's Bounty - start: diary page, Day 7 (text in _stellar_pages_p3.py; GMS
# playthrough, "Stellar Detective 3", 3:23 to 3:40)
execfile("scripts/quest/_stellar.py")

chase("The diary's seventh page has been restored!", True)
if readDiary():
    diaryMonologue(parentID, 7)
    finishPage(parentID, 18, PAGE_REWARD_EXP)
    closeDiary()
sm.dispose()
