# 38844 [Heliseum] Castle Reconnaissance
EDEA = 3001100
PARAM_4 = 4

sm.setSpeakerType(4)
sm.setSpeakerID(EDEA)
sm.setParam(PARAM_4)
sm.setInnerOverrideSpeakerTemplateID(EDEA)
sm.sendNext("I heard you helped with securing the central region. Thanks to you, the base seems stable now.")
sm.sendSay("Through Tiron's reconnaissance, we have some understanding of the situation in the downtown area. As expected, #rit was barely functioning as a city#k. Probably because Magnus didn't care about running it.")
sm.sendSay("Inside the Heliseum castle is a #bholy relic, the Outrigger#k, left behind by the Nova's ancient god to protect us. #rThat's what Magnus was after all along#k. The rest of the city could have burned for all he cared.")
sm.sendSay("From here, we're going into the #bcastle#k. But none of us quite know what to expect once we're inside.")
sm.sendSay("We've thrashed plenty of Specters out here in the city, #rbut there's been no sign of Magnus himself#k. He may not even be in the castle at all. Or he might be waiting to spring an ambush.")
sm.sendSay("We want you to try and scope out the castle, all the way to the #bTyrant's Throne#k at the center. Keep in mind there's a barrier there, and even if you can get past it, don't. We're not ready to fight Magnus head-on yet.")
sm.sendSay("Good luck, then.")
sm.startQuest(parentID)
sm.dispose()
