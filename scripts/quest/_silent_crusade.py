# Silent Crusade quest talks: the helpers shared by the quest scripts (execfile).
execfile("scripts/quest/_dialogue.py")


STARLING = 9073000
STARLING_EXCAVATION = 1541300
BASTILLE_CAMP = 9073003
BASTILLE_SAFE_HOUSE = 9073011
BASTILLE_TIME_LANE = 1541302
BASTILLE_LEAFRE = 2144002
BASTILLE_CORRUPTED = 2144008
CROW = 1541301
LORA = 1541303
HENCHMAN_A = 1541305
HENCHMAN_B = 1541306
RHINNE = 2144000
STARLING_PAST = 2144004
MAHA = 2144005
AFRIEN = 2144006
MERCEDES = 2144014
TAMIL = 2144009
TEMPLE_KEEPER = 2140000
ARKARIUM = 2144019
EGG_FOUND = 31184
POLEARM_RESTORED = 31183
BOX_SCENE_NPC = 37


def sayAs(npc, inner, text):
    npcSpeaker(npc, NPC_BOX)
    sm.setInnerOverrideSpeakerTemplateID(inner)
    return sm.sendSay(text)


def askAs(npc, inner, text):
    npcSpeaker(npc, NPC_BOX)
    sm.setInnerOverrideSpeakerTemplateID(inner)
    return sm.sendAskYesNo(text)


def say(npc, text, param=0):
    npcSpeaker(npc, param)
    return sm.sendSay(text)


def ask(npc, text, param=0):
    npcSpeaker(npc, param)
    return sm.sendAskYesNo(text)


def accept(npc, text, param=0):
    npcSpeaker(npc, param)
    return sm.sendAskAccept2(text)


def you(npc, text):
    return say(npc, text, PLAYER_SPEAKS)


def boxSay(inner, text, param=NPC_BOX):
    boxSpeaker(inner, param)
    return sm.sendSay(text)


def boxAsk(inner, text, param=NPC_BOX):
    boxSpeaker(inner, param)
    return sm.sendAskYesNo(text)


def boxAccept(inner, text, param=NPC_BOX):
    boxSpeaker(inner, param)
    return sm.sendAskAccept2(text)


def boxYou(text, param=PLAYER_SPEAKS):
    return boxSay(0, text, param)


def sceneSay(inner, text):
    boxSpeaker(inner, BOX_SCENE_NPC, 1)
    return sm.sendSay(text)


def sceneYou(text):
    boxSpeaker(0, BOX_FLIP, 1)
    return sm.sendSay(text)
