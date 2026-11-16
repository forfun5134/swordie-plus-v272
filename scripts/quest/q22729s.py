# id 22729 (Are Black Cats Unlucky?), field 331000000
sm.setSpeakerType(3)
sm.setParam(37)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(1531052) # Kinesis
sm.sendNext("A cat? Here? Hey kitty, shoo! This place is dangerous. ")
sm.setInnerOverrideSpeakerTemplateID(1531003) # Nero
sm.sendSay("#face4#Meow.")
sm.setInnerOverrideSpeakerTemplateID(1531052) # Kinesis
sm.sendSay("Geez, you're just a kitten. ")
sm.setInnerOverrideSpeakerTemplateID(1531003) # Nero
sm.sendSay("#face5#Meow! ")
sm.setInnerOverrideSpeakerTemplateID(1531052) # Kinesis
sm.sendSay("Aww, what are you so mad about? You're so tiny. Did you lose your mom? ")
sm.setInnerOverrideSpeakerTemplateID(1531003) # Nero
sm.sendSay("#face5#MEOW! ")
sm.setInnerOverrideSpeakerTemplateID(1531052) # Kinesis
sm.sendSay("Ha. Yeah, you've got some fight in you. You must be a stray. Wanna come with me?")
sm.setInnerOverrideSpeakerTemplateID(1531003) # Nero
sm.sendSay("#face4#...Meow! ")
sm.setInnerOverrideSpeakerTemplateID(1531052) # Kinesis
sm.sendSay("Good. Let's call you... Nero! How about Nero? ")
sm.setInnerOverrideSpeakerTemplateID(1531003) # Nero
sm.sendSay("#face4#..")
sm.setInnerOverrideSpeakerTemplateID(1531052) # Kinesis
sm.sendSay("#face2#You like that? Of course you do. Who's a good little Nero!")
sm.setInnerOverrideSpeakerTemplateID(1531003) # Nero
sm.sendSay("#face4#Meow... ")
sm.setInnerOverrideSpeakerTemplateID(1531052) # Kinesis
if not sm.sendAskYesNo("#fc0xFFbfbfbf#(Should I take this kitten with me? )#k"):
    sm.dispose()
sm.setQuestEx(22700, "kinetuto2", "1")
sm.setQuestEx(22700, "E1", "1")
sm.setQuestEx(22700, "E2", "1")
sm.setQuestEx(22700, "E3", "1")
sm.setQuestEx(22700, "V01", "1")
sm.setQuestEx(22700, "V02", "1")
sm.setQuestEx(22700, "kinetuto", "1")
sm.setQuestEx(22700, "blackCat", "2")
sm.setQuestEx(22700, "q21end", "0")
sm.setQuestEx(22700, "coNight", "1")
sm.sendSayOkay("#fc0xFFbfbfbf#(I better get back to Jay.)#k")
sm.startQuest(parentID)
