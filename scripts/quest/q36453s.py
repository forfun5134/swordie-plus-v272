# 36453 Start the Entry Test - Kiku, Physical Training Yard
BOX_CLOSEABLE = 36
KIKU = 1541142

sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(KIKU)
sm.sendNext("#face0#Welcome, everyone. My name is Kiku. I'm your first Trial instructor.")
sm.sendSay("#face0#We have quite a few people here today. It's good to see.")
sm.sendSay("#face0#I hope to see you all pass and become knights, but as you all know, the role of a knight calls for certain requirements.")
sm.sendSay("#face0#First, there's a simple fitness test. One can't carry out the duties of a knight without basic physical aptitude.")
sm.sendSay("#face0#All you have to do is follow me to the goal. There are even arrows to help you along. Just don't keep everyone waiting.")
sm.startQuest(parentID)
sm.dispose()
