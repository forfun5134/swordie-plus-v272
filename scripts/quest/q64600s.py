# 64600 [Home] Housewarming Party Invitations (start, Alvin): GMS asks this right after Decorating the House is handed
# in (q64599e, GMS 272.3 packet capture 2026-11-21, recording-03); this is for talking to Alvin again before it has
# started.
ALVIN = 9400921
INVITATIONS = 64600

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

from net.swordie.ms.client.character.home import Home
from net.swordie.ms.connection.packet.field import ScenePacket


def invitations():
    """[Home] Housewarming Party Invitations (64600): GMS asks right after Decorating the House is handed in."""
    answer = npc_line(ALVIN, "#face1#If you're okay with it, the best way is probably to go to the square and invite "
                             "everyone in person.\r\n#b#L0# Yep, let's do it!#l\r\n#L1# I need a minute first.#l")
    # "I need a minute first." from the packet capture; "Yep, let's do it!" from GMS footage (2026-11-21, the same
    # portrait as #face1#). Either way the quest starts with the guide arrow to the door.
    if answer == 1:
        npc_line(ALVIN, "#face1##h0#, you've got this. Amy and I will set up here.")
    else:
        npc_line(ALVIN, "#face1#Cool, we'll see you soon! Amy and I will prepare a little something to eat.")
    sm.getChr().write(ScenePacket.navigationToPortal(sm.getFieldID(), "out00"))
    sm.startQuestNoCheck(INVITATIONS)
    Home.refreshMenu(sm.getChr())  # GMS opens the invite menu (key 4) as 64600 starts

invitations()
sm.dispose()
