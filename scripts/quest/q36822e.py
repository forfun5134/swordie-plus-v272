# 36822 [Ren] Preparing for Winter - end
REN = 3006670
SAYA = 3006672

sm.setSpeakerType(3)
sm.setParam(36)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(REN)
sm.sendNext("#face0#Here, Saya. It might help if you eat one.")
sm.setInnerOverrideSpeakerTemplateID(SAYA)
sm.sendSay("#face0#...")
sm.sendSay("#face1#Thank you, Ren. I feel a little better.")
sm.setInnerOverrideSpeakerTemplateID(REN)
sm.sendSay("#face4##fc0xFFbfbfbf#(You don't look any better...)")
sm.sendSay("#face0#Well...you should rest. I'll be home soon.")
sm.completeQuest(parentID)
sm.addLevel(1)
sm.dispose()
