# 68549 [Sengoku Warriors] Skirmishes at the Shrine - start
KANNA = 9131016
MOURI = 9401182
PARAM = 36

def say(speaker, text, first=False):
    sm.setSpeakerType(3)
    sm.setColor(1)
    sm.setInnerOverrideSpeakerTemplateID(speaker)
    sm.setParam(PARAM)
    if first:
        sm.sendNext(text)
    else:
        sm.sendSay(text)

say(MOURI, "#face0#It seems the #rOda army's outpost#k is on the #beast side of Honnou-ji#k.", True)
say(MOURI, "#face0##bKenshin#k was scouting that area. How serendipitous that they should also retreat in that direction.")
say(MOURI, "#face0#I'd hoped we had set our enemy off-balance enough that we could regroup before the next balance...")
say(MOURI, "#face0#But now I would rather move first, before they can regroup themselves.")
say(MOURI, "#face0#It's possible that they would collapse on their own, cut off from their supply lines, but I don't want to leave anything to chance.")
say(MOURI, "#face0##rWipe out the enemy#k so that they have no hope of making a counterattack.")
sm.startQuestNoCheck(parentID)
sm.dispose()
