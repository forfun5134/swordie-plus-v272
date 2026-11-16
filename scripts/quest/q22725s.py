# id 22725 (Jay's On The Case), field 331002000
sm.setSpeakerType(3)
sm.setParam(37)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(1531001) # Jay
sm.sendNext("#face9#K, you need to get back here as soon as you can. I've discovered something very interesting.")
sm.setInnerOverrideSpeakerTemplateID(1531052) # Kinesis
sm.sendSay("You think I'm falling for that again? I'm not using my powers to get you snacks from the high shelves.")
sm.setInnerOverrideSpeakerTemplateID(1531001) # Jay
sm.sendSay("#face9#That was one time! And I'm not the one who put them up there. This is about the monsters you fought the other day.")
sm.setInnerOverrideSpeakerTemplateID(1531052) # Kinesis
sm.sendSay("#face4#The monsters? What did you find? C'mon, tell me.")
sm.setInnerOverrideSpeakerTemplateID(1531001) # Jay
sm.sendSay("#face9#Just get back here. I'm trying to be dramatic.")
sm.sendSay("#face9#And, since you mentioned snacks... We are out of ice cream, if you wanted to pick some up on the way.")
sm.setInnerOverrideSpeakerTemplateID(1531052) # Kinesis
if sm.sendAskYesNo("#fc0xFFbfbfbf#(I should return to our Hideout and talk to Jay.)#k\r\n\r\n#b#e(* You will be moved to the Hideout if you accept.)"):
    sm.createQuestWithQRValue(22700, "V01=1;V02=1;q21end=0;kinetuto=1;kinetuto2=1;E1=1;E2=1;E3=1")
    sm.startQuest(parentID)
    sm.warp(331001000)
