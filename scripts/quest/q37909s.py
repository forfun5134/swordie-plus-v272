# id 37909 ([Sellas] A Machine's Duty), field 450016020
sm.setSpeakerType(3)
sm.setParam(36)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(3003502) # Shubert
sm.sendNext("#face0#Got an update on the sonar. Those pulses are coming from #b#m450016060:##k.")
sm.sendSay("#face0#Let's follow the signal and see what's down there.")
sm.setSpeakerType(4)
sm.setSpeakerID(3004805) # Shubert
if sm.sendAskYesNo("#face0#Ollie and I will go on ahead. Meet us there."):
    sm.startQuest(parentID)
    sm.setQuestEx(37900, {"05": "h0", "11": "h0", "06": "h1", "12": "h1", "17": "h1"})
