# 59756 [Stellar Detectives] Pg. 16 - More Than a Memory - start: the diary's last page. Lines as on GMS; its header
# reads "Final Entry" rather than "Day 16". The page text is in _stellar_pages_p7.py.
execfile("scripts/quest/_stellar.py")

chase("The diary's last page has been restored!", True)
if readDiary():
    diaryMonologue(parentID, 16, header="[Case Diary: Final Entry]")
    finishPage(parentID, 57, 191500)
    closeDiary()
sm.dispose()
