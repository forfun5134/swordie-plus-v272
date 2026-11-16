sm.setSpeakerType(3)
sm.setParam(4)
sm.setInnerOverrideSpeakerTemplateID(2091011)
if sm.sendAskYesNo("You wish to leave already?\r\n\r\n#r#e* Caution: The party leader will automatically leave the party \r\nupon exiting the field.#k#n"):
    sm.warp(100000000, 3)
sm.dispose()
