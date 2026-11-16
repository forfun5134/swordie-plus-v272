# 58790 [Mushroom Shrine Tales] Tengu's Training - start
BOX_CLOSEABLE = 36
TENGU = 9111008
MOONLIGHT_BAMBOO_GROVE = 800026000
TENGU_9112038 = 9112038
PARAM_4 = 4

sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(TENGU)
sm.sendNext("#face0#Takeno is whole once more, thanks to you. Perhaps moreso even than before...")
sm.sendSay("#face0#Have the Wings of Fate been serving you well?")
sm.sendSay("#face0#I can train you to draw out their full potential")
sm.sendSay("#face0#It involves the Trial of the Crow, with which you are now intimately familiar. But we'll discuss the details in the #b#m800026000##k.")
sm.sendSay("#face0#If you're ready now, I can take you to the #b#m800026000##k.")
sm.setSpeakerType(4)
sm.setSpeakerID(TENGU_9112038)
sm.setParam(PARAM_4)
sm.setColor(0)
sm.setInnerOverrideSpeakerTemplateID(TENGU)
if not sm.sendAskYesNo("(Move to #b#m800026000##k now?)"):
    sm.dispose()
sm.startQuest(parentID)
sm.warp(MOONLIGHT_BAMBOO_GROVE)
sm.dispose()
