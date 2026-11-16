# Root Abyss opening quests 30002-30008: the talk helpers shared by their quest scripts (execfile).
execfile("scripts/quest/_dialogue.py")

MYSTERIOUS_GIRL = 1064001
NEINHEART = 1101002


def girl(text, param=0):
    npcSpeaker(MYSTERIOUS_GIRL, param)
    return sm.sendSay(text)


def you(text, param=PLAYER_SPEAKS):
    npcSpeaker(MYSTERIOUS_GIRL, param)
    return sm.sendSay(text)


def neinheart(text, param=0):
    npcSpeaker(NEINHEART, param)
    return sm.sendSay(text)


def askNeinheart(text):
    npcSpeaker(NEINHEART, 0)
    return sm.sendAskAccept2(text)
