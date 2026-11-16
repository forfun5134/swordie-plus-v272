# id 22720 (Jay's Gripe), field 331002000
sm.lockInGameUI(True, False)
sm.setSpeakerType(3)
sm.setParam(37)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(1531002) # Yuna
sm.sendNext("Kinesis! There you are. You jerk, I haven't heard from you in TWO DAYS. Have you been messing around with Jay this whole time?")
sm.setInnerOverrideSpeakerTemplateID(1531052) # Kinesis
sm.sendSay("He forgot to tell me you were waiting until just now! I came as soon as I could. You know how he gets when we're in the middle of one of his projects...")
sm.setInnerOverrideSpeakerTemplateID(1531002) # Yuna
sm.sendSay("#face1#And you can't keep track of your own schedule?")
sm.setInnerOverrideSpeakerTemplateID(1531052) # Kinesis
sm.sendSay("#face2#Well, I've got a lot going on...")
sm.setInnerOverrideSpeakerTemplateID(1531002) # Yuna
sm.sendSay("Just... try to show up for student council meetings, at least. I mean, you ARE the president! Did you look over the minutes?")
sm.playSound("Sound/SoundEff.img/PvP/80001740_Use", 100)
sm.onLayer(500, "0", 800, 0, 12, "Map/Effect2.img/kinesis/chaYuna", 5, True, -1, False)
sm.moveLayer(300, "0", -800, 0)
sm.sendDelay(5000)
sm.playSound("Sound/SoundEff.img/12thMS/jump_m", 100)
sm.offLayer(500, "0", False)
sm.moveLayer(300, "0", 800, 0)
sm.sendDelay(1000)
sm.completeQuestNoCheck(parentID)
sm.lockInGameUI(False, True)
