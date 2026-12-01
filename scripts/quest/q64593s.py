# 64593 [Home] A Moment's Rest (start, Alvin). Normally started by 64592's end; this is for talking to Alvin again.
# Lines and faces from a GMS packet capture (2026-11-21).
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

alvin("#face1#Why don't you try lying in bed? ")
alvin("#face2#You can lie down if you click the bed after getting close to it. Forget that I'm here, and tuck yourself "
      "in! ")
sm.startQuest(parentID)
sm.dispose()
