# 64603 [Home] Thanks, Ethan (start, Ethan, at the housewarming party): lines from a GMS 272.3 packet capture
# (2026-11-21, recording-03); he leaves when the quest is handed in.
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

npc_line(ETHAN, "#face1#How about the table? Pretty nice, yeah? ")
me("#bYes, it really is. ")
npc_line(ETHAN, "#face0#Ahem. I made this ESPECIALLY for you this time, so be grateful. ")
npc_line(ETHAN, "#face0#If it breaks, bring it in. I'll fix it ESPECIALLY for you. ")
me("#bI think it's a bit tilted right now... ")
npc_line(ETHAN, "#face2#What? Where? It's perfectly level!")
sm.completeQuestNoRewards(parentID)
sm.removeNpc(ETHAN)
sm.showQuestCompleteEffect()
sm.dispose()
