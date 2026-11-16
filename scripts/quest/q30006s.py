# 30006 [Root Abyss] Guardians of the World Tree - start
execfile("scripts/quest/_root_abyss.py")
ALICIA = 1541346
ABYSSAL_CAVE = 910700300


def alicia(text):
    boxSpeaker(ALICIA, BOX, 1)
    return sm.sendSay("#face0#" + text)


def thought(text):
    setSpeaker(SPEAKER_BOX, 0, BOX_FLIP, 1)
    return sm.sendSay(text)


sm.lockInGameUI(True, False)
sm.forcedInput(0)
sm.sendDelay(2000)
alicia("If I'm going to break the seal, I need to figure out who Eyepatch actually was.")
alicia("Those doors were made by the creeps who trapped me here. Whenever I try to go through it, the seal stops me.")
alicia("There could be some clue to his identity just outside those doors, for all I know.")
alicia("Hold on... Is it just me, or are you leaking white light?")
thought("What's going on? Wh-What? Something's pulling me in!")
sm.sendDelay(500)
sm.hideUser(True)
sm.sendDelay(1000)
alicia("#b#h0##k!")
sm.startQuest(parentID)
sm.warpInstanceIn(ABYSSAL_CAVE, 0)
sm.dispose()
