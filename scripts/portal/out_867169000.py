sm.setSpeakerType(3)
sm.setParam(4)
sm.setInnerOverrideSpeakerTemplateID(9402307)
if sm.sendAskYesNo("Do you want to go back to where you were?\r\nDon't worry--you can always return to the festival venue before the event ends!"):
    sm.warp(100000000, 5)
sm.dispose()
