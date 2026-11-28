def dive_deeper():
    sm.setSpeakerType(3)
    sm.setParam(56)
    sm.setColor(1)
    sm.sendNext("(Outside the submersible, ships are sinking endlessly into the dark...)")
    sm.setParam(36)
    sm.setInnerOverrideSpeakerTemplateID(3003502) # Shubert
    sm.sendSay("#face3#...")
    sm.setQuestEx(37900, {"07": "h1", "13": "h1"})
    sm.completeQuestNoCheck(parentID)
    sm.warp(450016100)
