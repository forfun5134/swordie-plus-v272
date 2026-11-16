# id 22726 (Codebreaker Jay 1), field 331001000
sm.setSpeakerType(3)
sm.setParam(37)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(1531001) # Jay
sm.sendNext("#face1#My money is on this being a trap. I don't think you should go.")
sm.setInnerOverrideSpeakerTemplateID(1531052) # Kinesis
sm.sendSay("If I don't go, how am I supposed to stop this WM from dropping monsters on everyone?")
sm.setInnerOverrideSpeakerTemplateID(1531001) # Jay
sm.sendSay("Well, it's not like I expected you'd listen. Just thought someone had to say it. So, what'll it be?")
res = sm.sendNext("All signs point to the school, and soon. Are you going?\r\n#b#L1#Wing it and hope for the best. Time to go back to school.#l\r\n#b#L2# Take a breather and maybe come up with one of those 'plans'.#l")
if res == 2 and not sm.sendAskYesNo("Yeah, figured. You've still got time to get over there and prepare. I'll back you up from here, of course."):
    sm.dispose()
sm.sendNext("I've got the location pinpointed. Looks like a classroom...and it's still occupied.")
sm.setInnerOverrideSpeakerTemplateID(1531052) # Kinesis
sm.sendSay("#fc0xFFbfbfbf#(Go to the school and look for anything weirder than usual.)#k")
sm.createQuestWithQRValue(22700, "kinetuto2=1;E1=1;E2=1;E3=1;V01=1;V02=1;kinetuto=1;q21end=0;coNight=1")
sm.startQuest(parentID)
