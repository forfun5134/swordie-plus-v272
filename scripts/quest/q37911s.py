# id 37911 ([Sellas] Sinking Ships), field 450016000
sm.setSpeakerType(3)
sm.setParam(36)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(3003502) # Shubert
sm.sendNext("#face0#Everyone strapped in? We're diving deeper.")
sm.setSpeakerType(4)
sm.setSpeakerID(3004804) # Shubert
if sm.sendAskYesNo("#face0#Ready to go?"):
    sm.startQuest(parentID)
    execfile("scripts/quest/_q37911_dive.py")
    dive_deeper()
