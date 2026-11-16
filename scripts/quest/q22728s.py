# id 22728 (Gathering Evidence ), field 331002100
sm.setSpeakerType(3)
sm.setParam(37)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(1531052) # Kinesis
sm.sendNext("What the heck did I just fight? They sure didn't seem alive... But I don't think they were robots, either.")
sm.setInnerOverrideSpeakerTemplateID(1531001) # Jay
sm.sendSay("They seem more like clouds of dust than anything else, but...\r\nHang on, didn't I hear rumors about something like that at another school?")
sm.setInnerOverrideSpeakerTemplateID(1531052) # Kinesis
sm.sendSay("Wait, I hear something upstairs. Back to work.")
sm.setInnerOverrideSpeakerTemplateID(1531001) # Jay
if not sm.sendAskYesNo("If you say so. Hey, if the monsters leave anything behind, can you collect 10 of 'em for me to poke at?"):
    sm.dispose()
sm.sendNext("Don't take too long, okay? And be careful.")
sm.setInnerOverrideSpeakerTemplateID(1531052) # Kinesis
sm.sendSay("#fc0xFFbfbfbf#(Go upstairs and collect 10 of whatever the Motes drop.)#k")
sm.startQuest(parentID)
