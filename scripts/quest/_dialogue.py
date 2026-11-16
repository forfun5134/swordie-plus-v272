# Speaker-box helpers and parameters shared by the quest-line helper files (execfile).

SPEAKER_BOX = 3
SPEAKER_NPC = 4
NOT_CANCELLABLE = 1
PLAYER_SPEAKS = 2
NPC_BOX = 4
BOX_CLOSEABLE = 36
BOX = 37
BOX_THOUGHT = 56
BOX_FLIP = 57
BOX_FLIP_INNER = 45


def setSpeaker(speakerType, speakerID, param, color):
    sm.setSpeakerType(speakerType)
    sm.setSpeakerID(speakerID)
    sm.setParam(param)
    sm.setColor(color)


def npcSpeaker(npc, param=0):
    setSpeaker(SPEAKER_NPC, npc, param, 0)


def boxSpeaker(inner, param, color=0):
    setSpeaker(SPEAKER_BOX, 0, param, color)
    sm.setInnerOverrideSpeakerTemplateID(inner)
