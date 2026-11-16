# 68531 [Kanna] Zipangu's World - end
BOX_CLOSEABLE = 36
KANNA = 9131016
YAMANAKA_YUKIMORI = 9401186
EXP = 1242
KANNA_STORY = 68540

sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(YAMANAKA_YUKIMORI)
sm.sendNext("#face1#Good. It suits you!")
sm.setInnerOverrideSpeakerTemplateID(KANNA)
sm.sendSay("#face0#Thank you.")
sm.setInnerOverrideSpeakerTemplateID(YAMANAKA_YUKIMORI)
sm.sendSay("#face0#Oh no, hold on.")
sm.sendSay("#face0#It looks like we're being tailed. Ready your weapon.")
sm.completeQuestNoRewards(parentID)
sm.giveExp(EXP)
sm.setQuestEx(parentID, "exp", "give")
sm.setQRValue(KANNA_STORY, "cond=1")
sm.showQuestCompleteEffect()
sm.dispose()
