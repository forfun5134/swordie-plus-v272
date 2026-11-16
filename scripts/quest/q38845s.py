# 38845 [Heliseum] Castle Guardian
EDEA = 3001100
PARAM_4 = 4

sm.setSpeakerType(4)
sm.setSpeakerID(EDEA)
sm.setParam(PARAM_4)
sm.setInnerOverrideSpeakerTemplateID(EDEA)
sm.sendNext("Oh, first I'll explain about the guardians. You're not from here, so you might not have heard of them before.")
sm.sendSay("In Heliseum, there were #rthree guardians#k who protected the throne. Each of them carried one of the throne's #bthree keys#k.")
sm.sendSay("Two of those guardians defected to Magnus before he took the castle. They might still be under his sway.")
sm.sendSay("We'll need the guardians' keys to get to that throne. For that, we'll need a plan.")
sm.startQuest(parentID)
sm.completeQuestNoRewards(parentID)
sm.giveExp(1072686)
sm.dispose()
