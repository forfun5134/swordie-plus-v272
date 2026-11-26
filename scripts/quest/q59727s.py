# 59727 [Stellar Detectives] Pg. 11 - The Belly of the Space-Beast - start: the diary's eleventh page (Day 11). Lines
# from the GMS playthrough (Jaqdaw, "Stellar Detective 4", 11:53 to 12:08); the page text is in _stellar_pages_p4.py.
execfile("scripts/quest/_stellar.py")

chase("The diary's eleventh page has been restored!", True)
if readDiary():
    diaryMonologue(parentID, 11)
    finishPage(parentID, 28, 186400)
    closeDiary()
sm.dispose()
