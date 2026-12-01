# 64592 [Home] A Sunny Space (start, Alvin). Normally started by the first visit's scene (field/enter_871000011);
# this is for talking to Alvin before it. Lines and faces from a GMS packet capture (2026-11-21).
ALVIN = 9400921
TIP = "Effect/DirectionWz2.img/effect/myHomeTuto/2"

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

alvin("#face1#I'll clean this up, so why don't you move the bed near a sunny window? ")
sm.onLayer(900, "0", 0, -80, 12, TIP, 4, False, -1, False)
alvin("#face1#You can enter layout mode, where you can move furnishings, by pressing #i3801392##t3801392# in the "
      "Home menu.")
alvin("#face1#After clicking the bed in layout mode, click the location you want for it. That's it!")
sm.offLayer(300, "0", False)
alvin("#face2#Would you like to try it? Move the bed wherever you want and then talk to me again.")
sm.startQuest(parentID)
sm.dispose()
