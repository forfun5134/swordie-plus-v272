# id 22720 (Jay's Gripe), field 331001000
sm.lockInGameUI(True, False)
sm.setSpeakerType(3)
sm.setParam(37)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(1531001) # Jay
sm.sendNext("And... Done. Cleared out all the bugs. I'll compile the data and then we can decide our next move.")
sm.setInnerOverrideSpeakerTemplateID(1531052) # Kinesis
sm.sendSay("You sure you don't need to start upgrading again? I'm going to outpace your system before you know it.")
sm.setInnerOverrideSpeakerTemplateID(1531001) # Jay
sm.sendSay("Hah, nothing you could do is gonna stop this thing from running as smooth as silk. So why don't you just stick to what you do best: moving stuff with your brain and wowing the crowds.")
sm.sendSay("...Which reminds me, are you EVER going to start covering your face when you do the superhero thing? Get with the times. Even my refrigerator has facial recognition.")
res = sm.sendNext("Seriously, can't you just wear a mask?\r\n#b\r\n#L1#Eh. Too much trouble.#l\r\n#L2#I don't have time to suit up in an emergency.#l\r\n#L3#I'm too beautiful, I can't deny the world this face.#l")
sm.createQuestWithQRValue(parentID, "done=1")
sm.sendNext("...I figured you'd say that. You really don't take this serious enough.")
sm.setInnerOverrideSpeakerTemplateID(1531052) # Kinesis
sm.sendSay("Fine. Give me your kitty mask. I was thinking about changing my name to Captain Fuzzums anyway.")
sm.setInnerOverrideSpeakerTemplateID(1531001) # Jay
sm.sendSay("First off, it's Commodore Fuzzums; he's a naval officer. Secondly, this is a limited edition preorder bonus, and if you know what's best for you, you'll keep your grubby mitts off it.")
sm.playSound("Sound/SoundEff.img/PvP/80001740_Use", 100)
sm.onLayer(500, "0", 800, 0, 12, "Map/Effect2.img/kinesis/chaJay", 5, True, -1, False)
sm.moveLayer(300, "0", -800, 0)
sm.sendDelay(5000)
sm.playSound("Sound/SoundEff.img/12thMS/jump_m", 100)
sm.offLayer(500, "0", False)
sm.moveLayer(300, "0", 800, 0)
sm.sendDelay(1000)
sm.sendNext("Oh, by the way, you're late. Yuna stopped by while you were in there and left this for you.")
sm.startQuest(parentID)
sm.setInnerOverrideSpeakerTemplateID(1531052) # Kinesis
sm.sendSay("Great, Student Council minutes. The highlight of my day.")
sm.setInnerOverrideSpeakerTemplateID(1531001) # Jay
sm.sendSay("You're the one who wanted to be president, hotshot. Anyway, she said she'll be at school, and you'll be signed up for another committee for every ten minutes she's waiting. So you may want to get going.")
sm.sendSay("You do remember the way, yeah? I know it's been a while since you bothered to show your face. Just go out and hang a right. And good luck.")
sm.setInnerOverrideSpeakerTemplateID(1531052) # Kinesis
sm.sendSay("#fc0xFFbfbfbf#(Go outside and find Yuna.)#k")
sm.sendDelay(1000)
sm.lockInGameUI(False, True)
