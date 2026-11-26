# 59753 [Stellar Detectives] Pg. 13 Nenne's Nightmare - start: the diary's thirteenth page (Day 13). Lines from the
# GMS playthrough (Jaqdaw, "Stellar Detective 6", 2:05 to 2:26); the page text is in _stellar_pages_p5.py.
execfile("scripts/quest/_stellar.py")

chase("The diary's thirteenth page has been restored!", True)
if readDiary():
    diaryMonologue(parentID, 13)
    finishPage(parentID, 54, 186400)
    closeDiary()
sm.dispose()
