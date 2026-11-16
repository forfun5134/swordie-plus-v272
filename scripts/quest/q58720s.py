# 58720 [Mushroom Shrine Tales] Kino Konoko's Request - start
KINO_KONOKO = 9110002
PARAM_4 = 4
MUSHROOM_SHRINE = 800000000

sm.setSpeakerType(4)
sm.setSpeakerID(KINO_KONOKO)
sm.setParam(PARAM_4)
sm.setInnerOverrideSpeakerTemplateID(KINO_KONOKO)
sm.sendNext("Hello #h0#, I am #p9110002# the shrine maiden who looks after the #m800000000#.")
if not sm.sendAskYesNo("I need your help... Would you please come see me?\r\n#b(You will be moved to the #m800000000# if you accept.)#k"):
    sm.dispose()
sm.sendNext("Thank you! I will summon you to the Mushroom Shrine.")
sm.completeQuestNoCheck(parentID)
sm.warp(MUSHROOM_SHRINE)
sm.dispose()
