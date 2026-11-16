# Dame Appropriation's Legion quests (16013, 16059, 503149, 503281): shared by their quest scripts (execfile).

execfile("scripts/quest/_dialogue.py")

DAME = 9010106


def speak():
    boxSpeaker(DAME, NPC_BOX)


def line(text, first=False):
    speak()
    if first:
        return sm.sendNext(text)
    return sm.sendSay(text)


def closing(text):
    speak()
    return sm.sendSayOkay(text)


def ask(text):
    speak()
    return sm.sendAskYesNo(text)


def reply(text):
    npcSpeaker(DAME, PLAYER_SPEAKS)
    return sm.sendSay(text)


def ready():
    union = chr.getUnion()
    return union is not None and (sm.hasFifthJob() or (sm.getUnionLevel() >= 500 and sm.getUnionCharacterCount() >= 3))
