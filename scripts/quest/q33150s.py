# 33150 The Three Bowmen - start
DOLPI = 1540503
BOX = 37

sm.lockInGameUI(True, False)
sm.setSpeakerType(3)
sm.setParam(BOX)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(DOLPI)
sm.sendNext("Ready, chief? It's a real honor to serve with you. The Empress goes on and on about how strong and smart and cute you are!")
sm.sendSay("I'm Dolpi. The big boring-looking one is my older brother Gupi. And the adorable, irritated one is my little sister Lepi.")
sm.sendSay("#b10 Boogies#k stuck her foot in it this time, so it's time for a big heroic rescue. You game?")
sm.sendSay("I'll go first, you come when you're ready! Won't even make you RPS for it!")
sm.sendDelay(100)
sm.sendDelay(2000)
sm.sendDelay(2000)
sm.completeQuestNoCheck(parentID)
sm.lockInGameUI(False, True)
sm.dispose()
