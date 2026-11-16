# 68530 [Kanna] Unfamiliar Hillside - end
BOX = 37
YAMANAKA_YUKIMORI = 9401186
LEVELS = 1

sm.setSpeakerType(3)
sm.setParam(BOX)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(YAMANAKA_YUKIMORI)
if sm.getChr().getHP() < sm.getChr().getMaxHP():
    sm.sendNext("#face0#You need to recover your strength. Please use the #bpotion#k!")
    sm.dispose()
sm.sendNext("#face0#You already look better. What a relief!")
sm.completeQuestNoRewards(parentID)
sm.addLevel(LEVELS)
sm.dispose()
