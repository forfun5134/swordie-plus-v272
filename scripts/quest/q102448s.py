# [Hyper Blink] Worlds Beyond
SPIEGELMANN = 9063175
BOX = 37
BOX_CLOSEABLE = 36
BOX_FLIP = 57
BOX_FLIP_CLOSEABLE = 56

sm.setSpeakerType(3)
sm.setColor(1)
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendNext("#face0#All we set out to do here has been done!")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendSay("#face0#Your final task is to break down the door that stands between you and the wider world!")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendSay("#face0#I do so look forward to seeing how much you'll grow in the future.")
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
answer = sm.sendAskYesNo("#face0#Now, then... Are you ready to leave this place, and begin your true journey?")
if not answer:
    sm.dispose()
sm.startQuest(parentID)
sm.setQuestEx(parentID, "step", "1")
sm.setQuestEx(parentID, "final", "0")
sm.hyperBlinkMission(parentID)
sm.hyperBlinkNotice(parentID)
sm.dispose()
