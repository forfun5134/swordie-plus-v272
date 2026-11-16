# 38406 Overshadowed Paradise - end
BOX_CLOSEABLE = 36
MASTER_TAI_YU = 3006280
GAON = 3006281
BAMBOO_RESTING_WINTER = 410007024

sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(MASTER_TAI_YU)
sm.sendNext("#face5#...")
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(GAON)
sm.sendSay("#face0#Those researchers over there look worried. I wonder what the problem is.")
sm.completeQuest(parentID)
sm.giveExp(3080802679)
sm.warp(BAMBOO_RESTING_WINTER)
sm.dispose()
