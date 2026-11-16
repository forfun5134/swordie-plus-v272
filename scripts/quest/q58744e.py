# 58744 [Mushroom Shrine Tales] The Plight of the Pale Specter - end
PALE_SPECTER = 9112009
PARAM_4 = 4
RESTING_PLACE = 800022180

sm.setSpeakerType(4)
sm.setSpeakerID(PALE_SPECTER)
sm.setParam(PARAM_4)
sm.setInnerOverrideSpeakerTemplateID(PALE_SPECTER)
if not sm.sendAskYesNo("Oh! You really got it! Quick, give it here!\r\n(You will be moved to a battle map if you accept.)"):
    sm.dispose()
sm.completeQuest(parentID)
sm.warpInstanceIn(RESTING_PLACE, 0)
sm.dispose()
