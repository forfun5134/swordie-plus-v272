# [Hyper Blink] Welcome Inside My Hat!
SPIEGELMANN = 9063175
BOX = 37
BOX_CLOSEABLE = 36
BOX_FLIP = 57
BOX_FLIP_CLOSEABLE = 56
GUIDE_UI = 1561

sm.setSpeakerType(3)
sm.setColor(1)
sm.completeQuest(parentID)
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendNext("#face0#Okay! Let's get started.\r\nTry to keep up!")
sm.openUI(GUIDE_UI)
sm.hyperBlinkNotice(parentID)
sm.dispose()
