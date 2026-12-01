# 64599 [Home] Decorating the House (start, Alvin): Ethan's table (2672016). From a GMS 272.3 packet capture
# (2026-11-21, recording-03): the table comes with the quest, before Alvin's first line.
from net.swordie.ms.client.character.home import Home
ALVIN = 9400921
AMY = 9400920
TABLE = 2672016

# Dialogue exactly as GMS sends it: NPC lines are box chat with param 0x25 and the portrait NPC as the inner speaker,
# the player's lines param 0x39. The texts carry GMS's own #face# and #b codes.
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

if not sm.canHold(TABLE, 1):
    sm.chat("Make room in your Use inventory first.")
else:
    sm.giveItem(TABLE, 1)
    sm.startQuest(parentID)
    alvin("#face2#Ta-da! I got a table from Ethan! And it was free! ")
    alvin("#face0#Hmm... There's a bit of issue, but it's not unusable. ")
    npc_line(AMY, "#face1#We also bought a clock from Miranda's shop! ")
    alvin("#face1#That's perfect! So, would you like to place the table and clock?")
    alvin("#face1#Oh, and wall furnishings like the clock can be placed on top of floor furnishings. That'll give your "
          "place a more natural, layered look!")
sm.dispose()
