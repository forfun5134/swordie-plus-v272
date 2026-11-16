# 1464 Arcane Stone of Tynerum
GODDESS_OF_TYNERUM = 1540944
SPIEGELETTE = 9063744
MEMORY_KEEPERS_ROOM = 270010111
BOX = 37
MAPLE_GUIDE_5TH_JOB = 102620

sm.setSpeakerType(3)
sm.setParam(4)
sm.setInnerOverrideSpeakerTemplateID(GODDESS_OF_TYNERUM)
sm.sendNext("I'm joking. This is what you want, right? I was going to give it to from the start. Hurry, take it.\r\n\r\n#b#i2435736:# #t2435736:# x1")
sm.completeQuest(parentID)
sm.setParam(3)
sm.sendSay("You've met the goddesses and collected all 3 Arcane Stones. The Memory Keeper said he would talk to you again... Time to hear his message.")
sm.setParam(BOX)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELETTE)
sm.sendSay("#face0#Now that you've met all #bthe Goddesses#k, it's time to return to the #bMemory Keeper#k.\r\nI'll take you straight to the #bMemory Keeper's Room#k!\r\n\r\n#r* Accept to be moved to the Memory Keeper's Room.")
sm.setQuestEx(MAPLE_GUIDE_5TH_JOB, "5step", "4")
sm.warpInstanceOut(MEMORY_KEEPERS_ROOM)
sm.dispose()
