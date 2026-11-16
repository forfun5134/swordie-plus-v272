# [Hyper Blink] The Might of the Elite Boss!
SPIEGELMANN = 9063175
BOX = 37
BOX_CLOSEABLE = 36
BOX_FLIP = 57
BOX_FLIP_CLOSEABLE = 56

sm.setSpeakerType(3)
sm.setColor(1)
if sm.getQuestEx(parentID, "crEqp") != "1":
    sm.setQuestEx(parentID, "crEqp", "1")
    sm.setParam(BOX)
    sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
    sm.sendNext("#face0#Let me match you up with some slightly stronger foes this time.")
    sm.setParam(BOX)
    sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
    sm.sendSay("#face0#I recommend heading to #fEffect/BasicEff.img/MainNotice/Event/Default/0# #bEvent List#k and receiving the Hyper Burning MAX growth support rewards. Use the included #b#i2637177:# #t2637177:##k to get some good starter equipment!")
    sm.dispose()
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendNext("#face0#While hunting #benemies near your level#k, there are other special foes besides Elite Monsters that may appear.")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendSay("#face0#You might also encounter #rElite Champions#k and #rElite Bosses#k.")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendSay("#face0#The creature you'll face this time is an #rElite Boss#k.")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendSay("#face0#Defeating an #rElite Boss#k will get you #b#i2433834:# #t2433834:##k, which opens the door to some fabulous items.")
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
answer = sm.sendAskYesNo("#face0#So, are you ready to take on an #bElite Boss#k? It'll appear as you defeat the monsters I summon for you!\r\n\r\n#r* Upon accepting, multiple monsters will spawn.")
if not answer:
    sm.dispose()
sm.setQuestEx(parentID, "step", "1")
sm.startQuest(parentID)
sm.hyperBlinkMission(parentID)
sm.dispose()
