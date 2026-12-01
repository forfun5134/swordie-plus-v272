# 64600 [Home] Housewarming Party Invitations: telling Alvin how it went, in your Home (npcSpeech 4). Lines, the
# invite tip picture and the record from a GMS 272.3 packet capture (2026-11-21, recording-03); after "Maybe next
# time." (not captured) the talk ends there, counted as done.

ALVIN = 9400921
TIP = "Effect/DirectionWz2.img/effect/myHomeTuto/4"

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

def mark_talk(mark):
    """Adds this talk to the quest's record, as GMS does after its last line ("NpcSpeech=94009261/...")."""
    value = sm.getQRValue(parentID) or ""
    done = value[len("NpcSpeech="):].split("/") if value.startswith("NpcSpeech=") else []
    done = [m for m in done if m]
    if mark not in done:
        done.append(mark)
    sm.setQRValue(parentID, "NpcSpeech=" + "/".join(done))

npc_line(ALVIN, "#face1#How did it go?")
npc_line(ALVIN, "#face0#Aww, I'm so excited! Oh, do you have any more friends to invite?")
sm.onLayer(900, "0", 0, -80, 12, TIP, 4, False, -1, False)
npc_line(ALVIN, "#face1#You can invite your friends by pressing the #i3801393# button in the Home menu and entering the "
                "character name of the person you want to invite.")
npc_line(ALVIN, "#face1#You can also invite a friend by right-clicking their character name in your \r\n#bfriend list "
                "window#k or #bchat window#k, and then clicking the\r\n[Invite to Home] button.")
sm.offLayer(300, "0", False)
answer = npc_line(ALVIN, "#face1#Would you like to invite some of your friends?\r\n#b#L0# I'll invite a few now.#l\r\n"
                         "#L1# Maybe next time.#l")
if answer == 0:
    npc_line(ALVIN, "#face1#Okay, talk to me again after you invite your friends!")
mark_talk("94009214")
sm.dispose()
