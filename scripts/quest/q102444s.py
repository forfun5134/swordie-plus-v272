# [Hyper Blink] Who's the Boss of the Monsters?
SPIEGELMANN = 9063175
BOX = 37
BOX_CLOSEABLE = 36
BOX_FLIP = 57
BOX_FLIP_CLOSEABLE = 56

sm.setSpeakerType(3)
sm.setColor(1)
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendNext("#face0#In your travels, have you ever beheld #bgiant monsters#k? Ones far larger and more imposing than others?")
sm.setParam(BOX_FLIP)
sm.sendSay("Giant monsters?!")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendSay("#face0#Oh, they are not merely giant monsters... They are #bElite Monsters#k!")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendSay("#face0##bElite Monsters#k are monsters that sometimes appear when hunting \r\n#benemies near your level#k.")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendSay("#face0#Elite Monsters have much #bmore HP and Attack Power#k than their normal counterparts,\r\nbut also give #bmore rewards#k!")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendSay("#face0#If you did the #r4th Job Advancement#k a long time ago\r\nbut #rhaven't learned a skill yet#k, I recommend you do so BEFORE you start hunting.")
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
answer = sm.sendAskYesNo("#face0#How would you like to face down an #bElite Monster#k right now? It'll appear as you defeat the monsters I summon for you!\r\n\r\n#r* Upon accepting, multiple monsters will spawn.")
if not answer:
    sm.dispose()
sm.startQuest(parentID)
sm.setQuestEx(parentID, "step", "1")
sm.hyperBlinkMission(parentID)
sm.dispose()
