# Lion King's Castle quests (1550-1567): shared by their quest scripts (execfile).

LION_CASTLE_J = 2161015
IFIA = 2161001
LUDEN = 2161002


def line(npc, text, first=False):
    sm.setSpeakerType(4)
    sm.setSpeakerID(npc)
    if first:
        return sm.sendNext(text)
    return sm.sendSay(text)


def start_and_move(npc, text, questID, field):
    sm.setSpeakerType(4)
    sm.setSpeakerID(npc)
    if sm.sendAskAccept2(text):
        sm.startQuest(questID)
        if sm.hasQuest(questID):
            sm.warp(field)
