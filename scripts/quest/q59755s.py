# 59755 [Stellar Detectives] Pg. 15 - Unfinished Business - start: the diary's fifteenth page (Day 15). Lines from the
# GMS playthrough (Jaqdaw, "Stellar Detective 7", 1:28 to 1:46); the page text is in _stellar_pages_p7.py.
execfile("scripts/quest/_stellar.py")

chase("The diary's fifteenth page has been restored!", True)
if readDiary():
    diaryMonologue(parentID, 15)
    finishPage(parentID, 56, 191500)
    closeDiary()
sm.dispose()
