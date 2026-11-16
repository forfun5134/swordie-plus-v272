# 68532 [Kanna] A Fresh Start - end
BOX_CLOSEABLE = 36
YAMANAKA_YUKIMORI = 9401186
RECON_LOG = 4037454
UNFAMILIAR_HILLSIDE = 874010018
LEVELS = 1

sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(YAMANAKA_YUKIMORI)
sm.sendNext("#face1#Excellent. It wouldn't do to have them report back to the #rOda army#k.")
sm.consumeItem(RECON_LOG, sm.getQuantityOfItem(RECON_LOG))
sm.completeQuestNoRewards(parentID)
sm.addLevel(LEVELS)
sm.warpInstanceOut(UNFAMILIAR_HILLSIDE, 0)
sm.dispose()
