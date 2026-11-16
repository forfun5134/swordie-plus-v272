# 1462 Arcane Stone of Maple World, start
GODDESS_OF_MAPLE_WORLD = 1540942

sm.setSpeakerType(3)
sm.setParam(4)
sm.setInnerOverrideSpeakerTemplateID(GODDESS_OF_MAPLE_WORLD)
sm.sendNext("You have done well. I and my sisters exist to safeguard this world and guide its heroes, but few ever come far enough to meet us.")
sm.sendSay("You wish to claim the power to control the Erdas, yes? It is natural, since you yourself are of the Erdas, as we all are. If you can release this energy from within you, it will unlock a new power for you to command. I shall aid you in this effort.")
sm.startQuest(parentID)
sm.sendPrev("But there is a question I wish to ask before that.\r\n\r\n#b(What does the goddess want to know from you?)#k")
sm.dispose()
