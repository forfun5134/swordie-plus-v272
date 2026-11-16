# Edelstein citizen quests 23000-23127: shared by their quest scripts (execfile).
execfile("scripts/quest/_dialogue.py")

BOX_CLOSEABLE_WIDE = 132

FERDI = 2580032
CLAUDINE = 2580033
ELEX = 2580034
BRIGHTON = 2580035
BELLE = 2580036
CHECKY = 2580037
SURL = 2152010
VITA = 2159490
ACE = 2150008
FERDI_NPC = 2152000
ELEX_NPC = 2152001
BRIGHTON_NPC = 2152002
BELLE_NPC = 2152003
CLAUDINE_NPC = 2152004
CHECKY_NPC = 2152005
BELLE_RESISTANCE = 2151002
CLAUDINE_RESISTANCE = 2151003
VITA_RESISTANCE = 2151005
SURL_ESCORT = 2159201


def speak(who, param):
    setSpeaker(SPEAKER_BOX, 0, param, 1)
    if who:
        sm.setInnerOverrideSpeakerTemplateID(who)


def line(who, text, first=False, param=BOX_CLOSEABLE):
    speak(who, param)
    if first:
        return sm.sendNext(text)
    return sm.sendSay(text)


def prompt(who, npc, param):
    speak(who, param)
    sm.setSpeakerType(SPEAKER_NPC)
    sm.setSpeakerID(npc)


def confirm(who, npc, text, param=BOX_CLOSEABLE):
    prompt(who, npc, param)
    return sm.sendAskYesNo(text)


def accept(who, npc, text, param=BOX_CLOSEABLE):
    prompt(who, npc, param)
    return sm.sendAskAccept2(text)


def menu(who, npc, text, param=BOX):
    prompt(who, npc, param)
    return sm.sendSay(text)


def quiz(who, npc, text, right, wrong, param=BOX):
    while True:
        pick = menu(who, npc, text, param)
        if pick == right:
            return
        if pick in wrong:
            line(who, wrong[pick], True)
            sm.dispose()


def begin(questID):
    sm.startQuest(questID)


def finish(questID):
    if sm.completeQuest(questID):
        sm.setQuestEx(questID, "exp", "give")
