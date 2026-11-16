# 58745 [Mushroom Shrine Tales] The Bachelor's Request - end
PETULANT_BACHELOR_SPECTER = 9112010
PARAM_16 = 16
PARAM_4 = 4

sm.setSpeakerType(4)
sm.setSpeakerID(PETULANT_BACHELOR_SPECTER)
sm.setParam(PARAM_16)
sm.sendNext("Here. I found your Gospel.")
sm.setParam(PARAM_4)
sm.setInnerOverrideSpeakerTemplateID(PETULANT_BACHELOR_SPECTER)
sm.sendSay("Awesome, you brought it! I can't wait to resurrect...")
sm.completeQuest(parentID)
sm.dispose()
