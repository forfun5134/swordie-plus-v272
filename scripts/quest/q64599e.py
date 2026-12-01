# 64599 [Home] Decorating the House (end, Alvin): the table and the clock placed in the house when you talk to him
# (Home.isPlaced). From a GMS 272.3 packet capture (2026-11-21, recording-03): Alvin's reminders for nothing placed,
# only the table and only the clock, the hand-in after Amy's "Not really?", and [Home] Housewarming Party Invitations
# (64600) asked right after it ("I need a minute first." from the capture, "Yep, let's do it!" from footage).
ALVIN = 9400921
AMY = 9400920
INVITATIONS = 64600
TABLE = 2672016
CLOCK = 2671002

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

def alvin(text):
    return npc_line(ALVIN, text)

def amy(text):
    return npc_line(AMY, text)

# what is placed now: GMS checks when you talk to him, so putting a piece away again counts (tested by Sena)
table = Home.isPlaced(sm.getChr(), TABLE)
clock = Home.isPlaced(sm.getChr(), CLOCK)
if table and clock:
    alvin("#face2#Did you place everything already?")
    alvin("#face1#Whoa! This place is actually starting to look livevable! I mean, not that it ever didn't, heh.")
    me("#bIt really feels like a home now! And I've got you two to thank for it. So, thank you!")
    alvin("#face1#Hey, it's what neighbors do! Let me know if you need my help in the future.")
    amy("#face0#Always glad to help! Especially with Mesos involved! Just saying...")
    me("#b...")
    alvin("#face3#...")
    amy("#face2#I'm kidding. Mostly. Kinda. Not really?")
    sm.completeQuestNoRewards(parentID)
    sm.showQuestCompleteEffectAfterLine()
    alvin("#face0#Ahem! Shall we invite the neighbors, then?")
    invitations()
elif table:
    alvin("#face2#The table is looking good, I bet the clock would look good near it.")
    alvin("#face1#Oh, and wall furnishings like the clock can be placed on top of floor furnishings. That'll give your "
          "place a more natural, layered look!")
elif clock:
    alvin("#face2#You only hung one clock, but the wall looks worlds better! Would you like to place the table, too?")
else:
    alvin("#face0#Did you forget how to place things? ")
    alvin("#face0#First, you have to double-click the table and clock in your inventory to move them to [Furnishing "
          "Storage]. ")
    alvin("#face0#Then, press the #i3801391# button in the Home menu to open your [Furnishing Storage] and double-click "
          "the item you want to place. ")
    alvin("#face1#If you click the location where you want to place the furniture and press the [Complete Placement] "
          "button, you're done! Do you want to try again?")
sm.dispose()
