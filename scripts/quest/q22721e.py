# id 22721 (Vice President's Piece), field 331002000
sm.lockInGameUI(True, False)
sm.setSpeakerType(3)
sm.setParam(37)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(1531002) # Yuna
sm.sendNext("Did you get all of the signatures? Good.")
sm.sendSay("#face3#Hey, Kinesis... Don't you think it's time to scale back the hero stuff a bit?")
sm.sendSay("#face3#It's great that you want to help people, but you're falling way behind in school. Not to mention the student council. Every time you no-show 'cause you're out levitating a car, I have to come up with a new lie to tell them...")
res = sm.sendNext("#face3#Nothing to say?\r\n#b#L1#Yuna, you worry too much. I can help you relax...#l\r\n#L2#Maybe you can tell me more about that last council meeting...#l")
sm.createQuestWithQRValue(parentID, "done1=1")
sm.setInnerOverrideSpeakerTemplateID(1531052) # Kinesis
sm.sendNext("#face2#Yuna... I know I ask a lot. But it's just because I know how smart and reliable you are. I couldn't do any of this without your help.")
sm.setInnerOverrideSpeakerTemplateID(1531002) # Yuna
sm.sendSay("#face1#Hmph...")
sm.sendSay("#face1#At least you used to put in some effort when you tried to butter me up. Maybe those lines work on your little fans, but they're not working on me. Please take this seriously.")
sm.setInnerOverrideSpeakerTemplateID(1531052) # Kinesis
sm.sendSay("Hey. Look me in the eyes. I take everything you say seriously.")
sm.setInnerOverrideSpeakerTemplateID(1531002) # Yuna
sm.sendSay("#face1#Oh, yeah? Then quit it with the awful lines and answer my question.")
sm.setInnerOverrideSpeakerTemplateID(1531052) # Kinesis
sm.sendSay("#face2#Sure, sure... Just remind me what it was?")
sm.setInnerOverrideSpeakerTemplateID(1531002) # Yuna
sm.sendSay("#face1#Why do I even try?")
sm.sendSay("#face2#Look... All I'm saying is, don't go getting yourself killed playing hero. I know you think you've got it all figured out, but the way you just throw yourself into danger...")
sm.setInnerOverrideSpeakerTemplateID(1531052) # Kinesis
sm.sendSay("#face2#Is that all you're worried about? Me getting hurt? And here I thought you wanted to spend more time with me...")
sm.setInnerOverrideSpeakerTemplateID(1531002) # Yuna
sm.sendSay("#face1#You--you're literally unbelievable. And I don't even mean the psychic powers. If you ever feel like having a real conversation, you know where to find me.")
sm.setInnerOverrideSpeakerTemplateID(1531001) # Jay
sm.sendSay("#face10##fs12#Ouch. This is like watching a train wreck.")
sm.setInnerOverrideSpeakerTemplateID(1531002) # Yuna
sm.sendSay("#face1#Rrgh... Just take this and go. I've got enough going on carrying the whole student council on my back--I don't have time for this right now.")
sm.sendSay("#face2##b(And I don't have the energy to keep worrying about you, either...)#k")
sm.createQuestWithQRValue(22700, "V01=1;V02=1;q21end=1;kinetuto=1;kinetuto2=1;E1=1;E2=1;E3=1")
sm.completeQuestNoCheck(parentID)
sm.sendDelay(1000)
sm.setInnerOverrideSpeakerTemplateID(1531001) # Jay
sm.sendNext("#face9#Y'know, you could stand to be a little nicer to Yuna.")
sm.setInnerOverrideSpeakerTemplateID(1531052) # Kinesis
sm.sendSay("#face2#Aw, c'mon. It's just a little harmless teasing. All in good fun, right?")
sm.sendSay("Anyway, why aren't you here? You keep talking about wanting some field testing.")
sm.setInnerOverrideSpeakerTemplateID(1531001) # Jay
sm.sendSay("#face9#You know the sun and I don't get along. Plus, I like giving orders from on high.")
sm.blind(True, 200, 0, 0, 0, 1300)
sm.sendDelay(1600)
sm.sayMonologue("#fs20#\r\n\r\n#fEffect/BasicEff.img/QuestAlert/Default/0#\r\nClick the lightbulb on the left side of your screen to check the quests that have arrived remotely.", 1)
sm.playExclSoundWithDownBGM("Voice3.img/Kinesis/guide_10", 100)
sm.blind(False, 0, 0, 0, 0, 1300)
sm.sendDelay(1600)
sm.lockInGameUI(False, True)
