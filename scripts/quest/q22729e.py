# id 22729 (Are Black Cats Unlucky?), field 331001000
sm.setSpeakerType(3)
sm.setParam(37)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(1531001) # Jay
sm.sendNext("Welcome ba-WHAT IS THAT.")
sm.setInnerOverrideSpeakerTemplateID(1531003) # Nero
sm.sendSay("#face4#Meow!")
sm.lockInGameUI(True, False)
sm.changeBGM("Bgm38.img/LifeIsComedy", 0, 0)
sm.sendDelay(1500)
sm.setInnerOverrideSpeakerTemplateID(1531001) # Jay
sm.sendNext("Y-you brought a CAT in here?! K, you don't know where that thing's been! It's going to get hair in my cooling fans! Or chew my cables! Knock my figures off the shelves! Get it OUT of here!")
sm.setInnerOverrideSpeakerTemplateID(1531052) # Kinesis
sm.sendSay("Aww, c'mon, Jay. Look at her tiny little face and her tiny little beans. Nero would be done for on the street. You want that on your conscience?")
sm.setInnerOverrideSpeakerTemplateID(1531003) # Nero
sm.sendSay("#face4#Meow... ")
sm.setInnerOverrideSpeakerTemplateID(1531052) # Kinesis
sm.sendSay("#face2#Here, feel how soft her ears are. They're sooo soft.")
sm.setInnerOverrideSpeakerTemplateID(1531001) # Jay
sm.sendSay("#face5#Get that away from me! Ugh... Fine. Do what you want. But if she pees on my servers, she's going through a window..")
sm.sendSay("#face5#Did you at least bring back something from the monsters? You know, the thing I asked for?")
sm.setInnerOverrideSpeakerTemplateID(1531052) # Kinesis
sm.sendSay("#face2#Yeah, chill. It's right here.")
sm.setInnerOverrideSpeakerTemplateID(1531001) # Jay
sm.sendSay("#face6#...Ugh, it's getting dust everywhere! Couldn't you have put it in a bag?")
sm.sendSay("#face8#You both just...stand over there. Away from me. Let me work.")
sm.setInnerOverrideSpeakerTemplateID(1531052) # Kinesis
sm.sendSay("#face2#Here, Nero, let's have a closer look.")
sm.setInnerOverrideSpeakerTemplateID(1531001) # Jay
sm.sendSay("#face7##fs30#KINESIS!")
sm.blind(True, 255, 0, 0, 0, 500)
sm.sendDelay(500)
sm.blind(True, 255, 0, 0, 0, 0)
sm.sendDelay(1200)
sm.blind(False, 0, 0, 0, 0, 1000)
sm.sendDelay(1400)
sm.sendDelay(3000)
sm.completeQuestNoCheck(parentID)
sm.lockInGameUI(False, True)
