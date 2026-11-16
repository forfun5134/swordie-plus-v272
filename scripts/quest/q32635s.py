# 32635 [Grand Athenaeum] Evidence in Ellin Forest - start
PARAM_5 = 5
EPHENIA = 2510002

sm.setSpeakerType(3)
sm.setParam(PARAM_5)
sm.setInnerOverrideSpeakerTemplateID(EPHENIA)
sm.sendNext("You wanted to know where the White Mage is? ")
sm.sendSay("Do you remember what he said before he left us? 'The ultimate light can only be found in the ultimate darkness'... So he went to the Forest of Peace, the darkest depths of our wooded land. ")
sm.sendSay("Daylight never reaches the Forest of Peace, leaving it in near-eternal night. I heard he was studying magic there. Surely this is enough information to get you going.")
sm.sendSay("If you do find him, give him my greetings... And remind him to return when his study of the light ends. And that...I will wait for him for as long as I can.")
sm.sendSay("You must tell him.\r\n\r\n#b(Exit Ellin Forest through the portal on the left.)#k")
sm.startQuest(parentID)
sm.dispose()
