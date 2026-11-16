# Heliseum reclamation quests 38850-38860 (Edea): shared by their quest and field scripts (execfile).
execfile("scripts/quest/_dialogue.py")

EDEA = 3001100
DOWNTOWN_BLACK_MARKET = 401040000
SCENE_BOX_WIDE = 45


def edea(text):
    npcSpeaker(EDEA)
    return sm.sendSay(text)


def you(text):
    npcSpeaker(EDEA, PLAYER_SPEAKS)
    return sm.sendSay(text)


def askEdea(text):
    npcSpeaker(EDEA)
    return sm.sendAskAccept2(text)


def scene(inner, param, text):
    setSpeaker(SPEAKER_BOX, 0, param, 1)
    if inner:
        sm.setInnerOverrideSpeakerTemplateID(inner)
    return sm.sendSay(text)


def thought(text):
    setSpeaker(SPEAKER_BOX, 0, BOX_FLIP, 1)
    return sm.sendSay(text)


def chat(inner, text):
    setSpeaker(SPEAKER_BOX, 0, NPC_BOX, 0)
    if inner:
        sm.setInnerOverrideSpeakerTemplateID(inner)
    return sm.sendSay(text)
