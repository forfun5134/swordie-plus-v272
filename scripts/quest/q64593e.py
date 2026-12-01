# 64593 [Home] A Moment's Rest (end, Alvin). As in GMS (tested 2026-11-20), it can be handed in without lying on the
# bed: Quest.wz gives it no requirement. Lines and faces from a GMS packet capture (2026-11-21).
ALVIN = 9400921

# Dialogue exactly as GMS sends it (packet capture 2026-11-21): NPC lines are box chat with param 0x25 (not
# cancellable, override speaker, box chat) and the portrait NPC as the inner speaker; the player's lines are param
# 0x39 (not cancellable, flipped, player as speaker, box chat). The texts carry GMS's own #face# and #b codes.
def npc_line(portrait, text):
    sm.resetParam()
    sm.setBoxChat()
    sm.setParam(0x25)
    sm.setInnerOverrideSpeakerTemplateID(portrait)
    return sm.sendNext(text)

def me(text):
    sm.resetParam()
    sm.setBoxChat()
    sm.setParam(0x39)
    return sm.sendNext(text)


def alvin(text):
    return npc_line(ALVIN, text)

alvin("#face1#How is it? Is it comfortable? ")
me("#bI guess so... ")
alvin("#face2#Ha! So, why not relax there for a bit! I've got a little gift for you, so sit tight while I get it.")
sm.completeQuest(parentID)
sm.dispose()
