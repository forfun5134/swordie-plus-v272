# 59743 [Stellar Detectives] Case Diary - start: re-read any restored page, or go back to a scene the player left
# unfinished (died in a fight or left mid-scene), which otherwise could not be started again.
execfile("scripts/quest/_stellar.py")

RESUME = 1000

unlocked = [page for page in DIARY_PAGES if sm.hasQuestCompleted(page[0])]
unfinished = unfinishedScene()
if unlocked or unfinished:
    setSpeaker(SPEAKER_NPC, CHASE, 0, 0)
    choices = ""
    if unfinished:
        choices += "\r\n#b#L%d#Go back to the case I left unfinished.#l#k" % RESUME
    choices += "".join("\r\n#L%d#%s#l" % (index, page[1]) for index, page in enumerate(unlocked))
    selection = sm.sendSay(CASE_DIARY_INTRO + choices)
    if selection == RESUME and unfinished:
        rememberReturnMap()
        sm.warp(unfinished[1])
    else:
        for index, text in enumerate(unlocked[selection][2]):
            # a ("chase", text) line is one of Chase's thoughts on the page: shown as the text alone here
            thought(text[1] if isinstance(text, tuple) else text, index == 0, 0)
sm.dispose()
