# 64600 [Home] Housewarming Party Invitations: inviting Ethan in the square (npcSpeech 3). Lines and the record
# from a GMS 272.3 packet capture (2026-11-21, recording-03).

ETHAN = 9400923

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

npc_line(ETHAN, "#face0#Ah, Alvin told me about the housewarming. I made that table, by the way. Too bad it's a "
                "practice piece, so I can't sell it. Bet it'd go for like three million Mesos.")
npc_line(ETHAN, "#face0#Anyways, I just have to go later, right? Kenneth is still out, so I'll have to leave him a note "
                "or something.")
mark_talk("94009233")
sm.dispose()
