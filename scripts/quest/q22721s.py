# id 22721 (Vice President's Piece), field 331002000
sm.setSpeakerType(3)
sm.setParam(37)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(1531002) # Yuna
sm.sendNext("#face3##b#h0##k, I can't go anywhere without seeing pictures of you and your extracurriculars. Why do you keep letting yourself get photographed?")
sm.setInnerOverrideSpeakerTemplateID(1531052) # Kinesis
sm.sendSay("What? Why are you whispering? I can't hear you.")
sm.setInnerOverrideSpeakerTemplateID(1531002) # Yuna
sm.sendSay("#face4#I'm trying not to be overheard! Have you seriously never kept a secret in your life before? What is your deal?")
sm.setInnerOverrideSpeakerTemplateID(1531001) # Jay
sm.sendSay("#face9##fs12#Something about this talk is giving me deja vu. Weird.")
sm.setInnerOverrideSpeakerTemplateID(1531052) # Kinesis
sm.sendSay("Relax. Only the three of us know the truth.")
sm.setInnerOverrideSpeakerTemplateID(1531002) # Yuna
sm.sendSay("For now! But... Ugh, whatever. I need you to do something. I need 100 student signatures for the gymnasium renovation.")
sm.setInnerOverrideSpeakerTemplateID(1531052) # Kinesis
sm.sendSay("#face2#I'm sure our lovely Vice President has already taken care of it?")
sm.setInnerOverrideSpeakerTemplateID(1531002) # Yuna
res = sm.sendNext("I got 97 signatures. I need YOU to get the remaining 3, #b#h0##k.\r\n#b#L1#I guess I can do that.#l\r\n#L2#Ehh, sounds like too much work.#l")
sm.sendNext("Huh. Are you turning over a new leaf? I didn't think you'd agree so easily.")
res = sm.sendAskYesNo("Get three student signatures. That's it! You can do that, right?")
sm.sendNext("I'll be waiting here.")
sm.setInnerOverrideSpeakerTemplateID(1531052) # Kinesis
sm.sendSay("#fc0xFFbfbfbf#(Look around the school for 3 students you can talk into signing the petition.)#k")
sm.startQuest(parentID)
