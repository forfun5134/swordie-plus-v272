# id 22711 (Check Yourself 1), field 331001110
sm.startQuest(parentID)
sm.setSpeakerType(3)
sm.setParam(37)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(1531001) # Jay
sm.sendNext("#face9#Let me see...got it. Perfect. Now, since I know you've suffered sooo greatly, I've got a little treat for you. It's Training Robot B! Get rid of 5 of 'em.")
sm.playSound("Sound/SoundEff.img/blackHeaven/metaldrop", 100)
sm.sendSay("#face9#Pick up anything you want with the Z key. I mean, if you want busted up robot parts, for some reason.")
sm.progressMessageFont(3, 20, 20, 0, "Pick up items by pressing the Z key.")
sm.playExclSoundWithDownBGM("Voice3.img/Kinesis/guide_12", 100)
sm.avatarOriented("UI/tutorial.img/kinesis/1")
sm.setParam(36)
sm.setInnerOverrideSpeakerTemplateID(1531052) # Kinesis
sm.sendNext("This is still taking forever. I'm gonna speed things up a bit.")
sm.setInnerOverrideSpeakerTemplateID(1531001) # Jay
sm.sendSay("#face9#Sure, whatever. Not like I spent a long time on that test plan or anything. I loaded your #bAttack Skills#k into the sensors' databases. So...go nuts, I guess.")
sm.lockInGameUI(True, False)
sm.playSound("Sound/Field.img/masteryBook/EnchantSuccess", 100)
sm.createQuestWithQRValue(22700, "V01=1;V02=1;kinetuto=1;E1=1;E2=1")
sm.sendDelay(2500)
sm.playExclSoundWithDownBGM("Voice3.img/Kinesis/guide_04", 100)
sm.lockInGameUI(False, True)
sm.warp(331001130)
