# 64600 [Home] Housewarming Party Invitations (end, Alvin): lines from a GMS 272.3 packet capture (2026-11-21,
# recording-03).
ALVIN = 9400921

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

npc_line(ALVIN, "#face2#Did you invite all of your friends?")
npc_line(ALVIN, "#face1#Okay, now all we have to do is wait for the guests.")
sm.completeQuestNoRewards(parentID)
sm.showQuestCompleteEffect()
sm.dispose()
