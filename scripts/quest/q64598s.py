# 64598 [Home] Miranda's Shop (start, Miranda): GMS starts it at the end of [Home] Housewarming Party Prep (q64597e),
# with this line and the shop (packet capture 2026-11-21, recording-03); this is for talking to Miranda again.
MIRANDA = 9400924
SHOP = 9400952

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

sm.startQuest(parentID)
npc_line(MIRANDA, "#face0#Well, when you put it like that... I don't have much in stock right now, but you're welcome "
                  "to pick something.")
sm.openShop(SHOP)
sm.dispose()
