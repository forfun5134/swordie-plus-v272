# 64597 [Home] Housewarming Party Prep (end, Miranda, Town Square): from a GMS 272.3 packet capture (2026-11-21,
# recording-03). GMS hands it in after Miranda's "...", starts [Home] Miranda's Shop (64598) and opens her shop
# (9400952, Miranda's Shop) after her next line.
AMY = 9400920
MIRANDA = 9400924
MIRANDA_SHOP = 64598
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

def amy(text):
    return npc_line(AMY, text)

def miranda(text):
    return npc_line(MIRANDA, text)

me("#bHe... Hello! ")
amy("#face0#Hi, Miranda! ")
miranda("#face0#...? ")
me("#bAre you open right now? ")
miranda("#face0#As you can see, I'm working on a new product right now.")
amy("#face0#Well gee, that doesn't help us! #h0# is going to have a housewarming party, and we need something to spruce "
    "up those bare walls. ")
amy("#face1#And, of course, what would be better for that than Miranda's magnificent work! ")
miranda("#face1#...")
sm.completeQuestNoRewards(parentID)
sm.startQuestNoCheck(MIRANDA_SHOP)
sm.showQuestCompleteEffect()
miranda("#face0#Well, when you put it like that... I don't have much in stock right now, but you're welcome to pick "
        "something.")
sm.openShop(SHOP)
sm.dispose()
