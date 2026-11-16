# 1466 A Greater Power, start
MEMORY_KEEPER = 2140001
LOST_TEMPLE_KEEPER = 3548
BIRTH_OF_ARCANE_RIVER = 993063092
MAPLE_GUIDE_ARCANE = 102619

REQUIRED_QUESTS = "Road to the Past\r\nThe One Who Walks Down Memory Lane\r\nThe One Who Walks Down the Road of Regrets\r\nThe One Who Walks Down the Road to Oblivion\r\nLost Temple Keeper"
REQUIRED_AFTER_LOST_TEMPLE_KEEPER = "The One Who Walks Down the Road of Regrets\r\nThe One Who Walks Down the Road to Oblivion\r\nAmnesiac Temple Keeper"

sm.setSpeakerType(3)
sm.setParam(4)
sm.setInnerOverrideSpeakerTemplateID(MEMORY_KEEPER)
required = REQUIRED_AFTER_LOST_TEMPLE_KEEPER if sm.hasQuestCompleted(LOST_TEMPLE_KEEPER) else REQUIRED_QUESTS
sm.sendNext("I have something to say before you leave for #bArcane River#k.\r\n\r\n\r\n#b(You must complete\r\nthe following quests before you can complete later storyline.)#r\r\n\r\n" + required)
if sm.sendAskYesNo("What I observed that day...must have been the #bbirth of the Arcane River#k. Would you like to hear about that day?\r\n\r\n#b(Accept to hear the Memory Keeper's memory.)"):
    sm.setQuestEx(MAPLE_GUIDE_ARCANE, "arcane", "2")
    sm.warp(BIRTH_OF_ARCANE_RIVER)
sm.dispose()
