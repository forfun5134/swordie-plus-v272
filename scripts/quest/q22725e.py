# id 22725 (Jay's On The Case), field 331001000
sm.setSpeakerType(3)
sm.setParam(37)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(1531001) # Jay
sm.sendNext("Finally here? Good. Wash your hands before you touch any of my stuff.")
sm.setInnerOverrideSpeakerTemplateID(1531052) # Kinesis
sm.sendSay("Give it a rest. You clean your gear at least twice a day. I'm dying to hear your big news.")
sm.setInnerOverrideSpeakerTemplateID(1531001) # Jay
sm.sendSay("#face3#Ok. This is really cool.")
sm.lockInGameUI(True, False)
sm.changeBGM("Bgm43.img/Unknown Part Of City", 0, 0)
sm.blind(True, 200, 0, 0, 0, 1300)
sm.sendDelay(1600)
sm.sendNext("I've been tracing someone online with the handle WM. They've been posting these big blocks of meaningless text all over the internet. And I mean everywhere--social media, comment threads, even a few forums.")
sm.sendSay("A couple of the more intense cryptography nerds took a poke at them, in case it was a code, but it never went anywhere. So people just kinda ignored 'em for a while.")
sm.sendSay("But then, people started noticing that the timestamps on the posts lined up with the weird stuff happening in the city. Whenever WM posts, monsters show up a minute or two later.")
sm.sendSay("So they started to get this cult following, with people saying WM was a prophet...")
sm.setInnerOverrideSpeakerTemplateID(1531052) # Kinesis
sm.sendSay("Ridiculous. People online will believe anything.")
sm.setInnerOverrideSpeakerTemplateID(1531001) # Jay
sm.sendSay("Like someone running around rescuing people with psychic powers, you mean? Anyway, some of us are smart enough to figure out what's really going on.")
sm.setInnerOverrideSpeakerTemplateID(1531052) # Kinesis
sm.sendSay("Does that mean you cracked WM's code, Jay?")
sm.setInnerOverrideSpeakerTemplateID(1531001) # Jay
sm.sendSay("Obviously. I needed something to keep me awake this morning.")
sm.sendSay("The only reason the others couldn't crack it is because WM is using a local TV broadcast as part of the key. The code itself was barely more complicated than a book cipher--find the right channel, grab a word from the specific timestamp, repeat to decode the message.")
sm.sendSay("It really seems like WM wanted it decrypted. So that's now number one on my list of worries.")
sm.setInnerOverrideSpeakerTemplateID(1531052) # Kinesis
sm.sendSay("Huh. Do you think the police know?")
sm.setInnerOverrideSpeakerTemplateID(1531001) # Jay
sm.sendSay("Seriously? The police don't know videos have comment sections. But I hacked their server anyway, and there's no chatter in their cyber crimes division.")
sm.setInnerOverrideSpeakerTemplateID(1531052) # Kinesis
sm.sendSay("So... what does the code say?")
sm.setInnerOverrideSpeakerTemplateID(1531001) # Jay
sm.sendSay("It describes exactly where and when the monsters will appear. The most recent one says that the next attack... #bIt's at school#k.")
sm.setInnerOverrideSpeakerTemplateID(1531052) # Kinesis
sm.sendSay("#face0#...Really.")
sm.setInnerOverrideSpeakerTemplateID(1531001) # Jay
sm.sendSay("#face0#I think you're being targeted, K.")
sm.blind(False, 0, 0, 0, 0, 1300)
sm.sendDelay(1600)
sm.completeQuestNoCheck(parentID)
sm.lockInGameUI(False, True)
