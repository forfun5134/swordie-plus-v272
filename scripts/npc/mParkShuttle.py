# Monster Park Shuttle

if sm.getFieldID() != 951000000:
    if sm.sendAskYesNo("Would you like to go to the monster park?"):
        sm.warp(951000000)
else:
    sm.setSpeakerType(3)
    sm.setParam(4)
    sm.setColor(0)
    sm.setInnerOverrideSpeakerTemplateID(9071003)
    if sm.sendAskYesNo("Hey there! Need a lift back to town? That's what the Monster Park Shuttle is for!"):
        if sm.getReturnField() > 0:
            sm.warp(sm.getReturnField())
        else:
            sm.warp(100000000, 20)
