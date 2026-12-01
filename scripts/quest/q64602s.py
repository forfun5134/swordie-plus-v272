# 64602 [Home] Thanks, Miranda (start, Miranda, at the housewarming party): her gift (2672018) and lines from a GMS
# 272.3 packet capture (2026-11-21, recording-03). GMS hands the quest in with the gift, before her first line; she
# leaves when the talk ends.
MIRANDA = 9400924
GIFT = 2672018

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

if not sm.canHold(GIFT, 1):
    sm.chat("Make room in your Use inventory first.")
else:
    sm.giveItem(GIFT, 1)
    sm.completeQuestNoRewards(parentID)
    npc_line(MIRANDA, "#face0#[#i2672018:##t2672018#] \r\nHere's a housewarming gift!")
    me("#bWow! Did you make this? It's so nice. How can you grow it like this? The leaves are shimmering! ")
    npc_line(MIRANDA, "#face0#...I bought it. ")
    me("#bAh, thank you, Miranda. I'll take good care of it.")
    sm.removeNpc(MIRANDA)
    sm.showQuestCompleteEffect()
sm.dispose()
