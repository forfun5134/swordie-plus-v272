# 59700 [Stellar Detectives] The Erased Diary - start
execfile("scripts/quest/_stellar.py")

boxSpeaker(CHASE, 5)
sm.sendNext("This content is best experienced at a resolution of 1024x768 or more.")
chase("You found an Old Diary inside your bag. When did you get this?", True)
chase("Your memory is a bit hazy, but the Old Diary seems somehow familiar.")
if chaseMenu("Do you want to read it?\r\n#b#L0#Open the diary.#l\r\n#L1#Read it later.#l") != 0:
    sm.dispose()
chase("Hmm... there are a few words here and there but the diary is mostly blank.", True)
chase("What's this written on the last page? It looks like it was scribbled in a hurry.")
chase("'PULSAR must be stopped!'")
chase("What is PULSAR? This looks pretty important. I GUESS I should probably investigate.")
finishPage(parentID, 1, FIRST_PAGE_REWARD_EXP)
sm.dispose()
