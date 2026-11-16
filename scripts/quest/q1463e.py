# 1463 Arcane Stone of Grandis, end
GODDESS_OF_GRANDIS = 1540943
SPIEGELETTE = 9063744
BOX = 37
DESERTED_CAMP = 105300000

sm.setSpeakerType(3)
sm.setParam(4)
sm.setInnerOverrideSpeakerTemplateID(GODDESS_OF_GRANDIS)
sm.sendNext("This is what you need. Take it.\r\n\r\n#b#i2435735:# #t2435735:# x1")
sm.completeQuest(parentID)
sm.setParam(3)
sm.sendSay("You passed the test of the goddess, and received the Arcane Stone. Find the other goddesses.\r\n\r\n#b#p1540944##k: Dark World Tree's #b#m105300000##k")
sm.setParam(BOX)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELETTE)
sm.sendSay("#face0#Now that you've met the #bGoddess of Grandis#k, let's meet the #bGoddess of Tynerum#k.\r\nI'll take you to the #bDeserted Camp#k!\r\n\r\n#r* Accept to be moved to the Deserted Camp.")
sm.warpInstanceOut(DESERTED_CAMP)
sm.dispose()
