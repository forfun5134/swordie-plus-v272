# id 37907 ([Sellas] Speaking With Light), field 450016020
sm.setSpeakerType(3)
sm.setParam(36)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(3003502) # Shubert
sm.sendNext("#face0#Visibility is better out here than I expected. Good, we'll need it.")
sm.sendSay("#face0#We can't talk with these helmets on, so Ollie's going to learn some hand signals before we go any further.")
sm.setInnerOverrideSpeakerTemplateID(3003500) # Ollie
sm.sendSay("#face0#Hand signals? Okay!")
sm.setSpeakerType(4)
sm.setSpeakerID(3004805) # Shubert
if sm.sendAskYesNo("#face0#Mind clearing out our practice area? Take out 100 #b#o8642100:##k monsters nearby."):
    sm.startQuest(parentID)
