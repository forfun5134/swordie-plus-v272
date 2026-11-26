# 59725 [Stellar Detectives] Pg. 10 - The Stellar Detectives - start: the diary's tenth page (Day 10). Lines from the
# GMS playthrough (Jaqdaw, "Stellar Detective 4", 9:56 to 10:20); the page text is in _stellar_pages_p4.py.
execfile("scripts/quest/_stellar.py")

chase("The diary's tenth page has been restored!", True)
if readDiary():
    diaryMonologue(parentID, 10)
    finishPage(parentID, 26, 186400)
    closeDiary()
sm.dispose()
