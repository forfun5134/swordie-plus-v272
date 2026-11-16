# 59743 [Stellar Detectives] Case Diary - start
execfile("scripts/quest/_stellar.py")

unlocked = [page for page in DIARY_PAGES if sm.hasQuestCompleted(page[0])]
if unlocked:
    setSpeaker(SPEAKER_NPC, CHASE, 0, 0)
    choices = "".join("\r\n#L%d#%s#l" % (index, page[1]) for index, page in enumerate(unlocked))
    selection = sm.sendSay(CASE_DIARY_INTRO + choices)
    for index, text in enumerate(unlocked[selection][2]):
        thought(text, index == 0, 0)
sm.dispose()
