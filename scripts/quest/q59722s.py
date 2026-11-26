# 59722 [Stellar Detectives] Pg. 9 - Warrior from the East - start: the diary's ninth page (Day 9). Lines from the
# GMS playthrough (Jaqdaw, "Stellar Detective 4", 4:54 to 5:10); the page text is in _stellar_pages_p4.py.
execfile("scripts/quest/_stellar.py")

chase("The diary's ninth page was restored!", True)
if readDiary():
    diaryMonologue(parentID, 9)
    finishPage(parentID, 23, 181300)
    closeDiary()
sm.dispose()
