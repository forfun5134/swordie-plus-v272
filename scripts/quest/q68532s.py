# 68532 [Kanna] A Fresh Start - start
BOX_CLOSEABLE = 36
YAMANAKA_YUKIMORI = 9401186
YAMANAKA_YUKIMORI_NPC = 9402392
UNFAMILIAR_HILLSIDE_FIGHT = 874010300

sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(YAMANAKA_YUKIMORI)
sm.sendNext("#face0#I know you're not back to your #bfull strength#k, but we have no choice but to fight.")
sm.sendSay("#face0#Even if we've been weakened, so have our enemies. And you're still a skilled fighter, #b#h0##k.")
sm.setSpeakerType(4)
sm.setSpeakerID(YAMANAKA_YUKIMORI_NPC)
if not sm.sendAskYesNo("#face0#Are you ready?"):
    sm.dispose()
sm.startQuestNoCheck(parentID)
sm.warpInstanceIn(UNFAMILIAR_HILLSIDE_FIGHT, 0)
sm.dispose()
