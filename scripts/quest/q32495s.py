# 32495 [Kritias] The Magic Professor - start
KRITIAS_GENERAL_S_PET = 32494
NPC_2232006 = 2232006
PARAM_2 = 2
KRITIAS_A_PARANOID_SCHOOLBOY = 32496
SOUTHEASTERN_BARRACKS = 241000210

sm.setSpeakerType(4)
sm.setSpeakerID(NPC_2232006)
sm.sendNext("The metal you brought me has some tingling mystical resonance left in it. It'll take a while to fully analyze. But you had something else to ask me, didn't you?")
sm.setParam(PARAM_2)
sm.sendSay("#b(You explain to Beatrice everything that has happened so far. You say that you are here to investigate Kritias, but everything seems strangely off. Like it's from the wrong time.)#k")
sm.setParam(0)
sm.sendSay("...Kritias has felt chronologically be-wobbled ever since the Black Mage invaded. It could explain why we seem strange to you. The castle has been floating in the sky ever since that day.")
sm.setParam(PARAM_2)
sm.sendSay("#bYou mean the castle wasn't always like that?#k")
sm.setParam(0)
sm.sendSay("Did you see the #bRuins#k in the center of the village? That's where the royal castle was originally located. I wonder what principle is behind the floating castle. I'm simply astonished at it.")
sm.setParam(PARAM_2)
sm.sendSay("#bDo you think the Black Mage is behind this?#k")
sm.setParam(0)
sm.sendSay("That's highly likely. So, Ranheim Academy right behind me is currently protected by the protective magic. We must stop Black Mage from taking control of Ranheim Academy where intellectuals study the highest level of magic available in Kritias where magic is highly advanced.")
if sm.sendAskAccept2("I must start investigating it in earnest now. It'll probably take awhile to analyze it. Why don't you talk to the other residents of the village in the meantime?"):
    sm.startQuest(parentID)
    sm.sendSayOkay("You should be able to find a student called #bChen#k near this area. Although he wasn't born in Kritias, he's staying here for his study. I think he's greatly concerned at the moment. So, would you please tell him about the outside world's current circumstances?")
    sm.giveExp(24283675)
    sm.completeQuest(parentID)
    sm.startQuest(KRITIAS_A_PARANOID_SCHOOLBOY)
    sm.warp(SOUTHEASTERN_BARRACKS)
sm.dispose()
