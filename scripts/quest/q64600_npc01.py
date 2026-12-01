# 64600 [Home] Housewarming Party Invitations: inviting Trudy in the square (npcSpeech 1). Lines and the record
# from a GMS 272.3 packet capture (2026-11-21, recording-03).

TRUDY = 9400926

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

npc_line(TRUDY, "#face0#Housewarming? What's housewarming?")
me("#bIt's about inviting your neighbors to see your house, and sharing some food, and... Call it a play date.")
npc_line(TRUDY, "#face1#Eee! I love it. I want to go to the housewarming!")
mark_talk("94009261")
sm.dispose()
