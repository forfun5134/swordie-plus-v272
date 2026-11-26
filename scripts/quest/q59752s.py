# 59752 [Stellar Detectives] Pg. 12 Tutu's Transformation - start: the diary's twelfth page (Day 12). Lines from the
# GMS playthrough (Jaqdaw, "Stellar Detective 5", 1:22 to 1:38); the page text is in _stellar_pages_p5.py.
execfile("scripts/quest/_stellar.py")

chase("The diary's twelfth page has been restored!", True)
if readDiary():
    diaryMonologue(parentID, 12)
    finishPage(parentID, 53, 186400)
    closeDiary()
sm.dispose()
