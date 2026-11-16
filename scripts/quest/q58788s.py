# 58788 [Mushroom Shrine Tales] The Fox Avenger - start
BOX = 37
IZUNA = 9111007

sm.setSpeakerType(3)
sm.setParam(BOX)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(IZUNA)
sm.sendNext("#face1##h0#! All of the Fox Yokai of Fox Mountain are grateful for your help. I prepared a small gift for you... Please accept this!")
sm.completeQuestNoCheck(parentID)
sm.dispose()
