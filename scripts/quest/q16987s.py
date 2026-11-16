# 16987 [Lv. 275 Achievement] Symbol of Brilliant Honor - start
CYGNUS = 1101000
PARAM_4 = 4

sm.setSpeakerType(4)
sm.setSpeakerID(CYGNUS)
sm.setParam(PARAM_4)
sm.setInnerOverrideSpeakerTemplateID(CYGNUS)
sm.sendNext("#h0#, you've improved quite a bit since the last time I saw you.")
if not sm.sendAskYesNo("On behalf of the Explorers, Cygnus Knights, Resistance, Heroes, the Nova, the Flora, the Anima, the Transcendents of Time, and the telekinetic from Friends World, I'd like to express our gratitude."):
    sm.dispose()
sm.startQuest(parentID)
sm.dispose()
