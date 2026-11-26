# 59756 [Stellar Detectives] Pg. 16 - More Than a Memory - start: the diary's last page. Lines from the GMS playthrough
# (Jaqdaw, "Stellar Detective 7", 8:56 to 9:21). Its header reads "Final Entry" rather than "Day 16", so the monologue
# is played here (the same as _stellar.diaryMonologue otherwise); the page text is in _stellar_pages_p7.py.
execfile("scripts/quest/_stellar.py")

chase("The diary's last page has been restored!", True)
if readDiary():
    lines = [page for page in DIARY_PAGES if page[0] == parentID][0][2]
    sm.lockInGameUI(True, False)
    sm.blind(True, DIARY_BLIND_ALPHA, 0, 0, 0, DIARY_BLIND_MS)
    sm.sendDelay(2200)
    sm.sayMonologue("[Case Diary: Final Entry]", False)
    for index, text in enumerate(lines):
        sm.sayMonologue(text, index == len(lines) - 1)
    sm.sendDelay(SCENE_BEAT_MS)
    finishPage(parentID, 57, 191500)
    closeDiary()
sm.dispose()
