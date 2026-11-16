# [Ellinel Fairy Academy] Combing the Academy 2
sm.setSpeakerType(4)
sm.setSpeakerID(1500011)
sm.setParam(0)
if sm.sendAskAccept2("If this note is accurate, the secret thing they were working on will be around the dormitories. The boys' hall stretches across most of the second floor. Let's try there."):
    sm.sendNext("I, uh, I'm going to hang out here until you're done. I need to look around...\r\n#b(Check the dormitories on both ends of the 2nd floor.)#k")
    sm.startQuest(parentID)
