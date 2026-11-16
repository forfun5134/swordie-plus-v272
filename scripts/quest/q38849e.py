# 38849 [Heliseum] Mad Scientist Treglow
EDEA = 3001100

sm.setSpeakerType(4)
sm.setSpeakerID(EDEA)
sm.sendNext("You got the key? ...That's it. I'm sure Treglow would have thanked you if he could have.")
sm.sendSay("Don't get me wrong. I don't exactly sympathize with him. He did fail as a guardian.")
sm.sendSay("But he was an old colleague of mine. And he was suffering.")
sm.completeQuest(parentID)
sm.giveExp(3404611)
sm.dispose()
