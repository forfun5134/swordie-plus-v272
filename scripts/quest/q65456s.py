# [Familiar] Roro's First Update (65456): Roro updates the summon slots
BOX = 37
RORO = 9133403
BOX_FLIP = 57
FAMILIAR_RORO_S_SECOND_UPDATE = 64996

sm.setSpeakerType(3)
sm.setParam(BOX)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(RORO)
sm.sendNext("#face0#Roro! We're way behind on software updates!")
sm.sendSay("#face0#Press the update button right here!")
sm.setParam(BOX_FLIP)
sm.sendSay("This button?")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(RORO)
sm.sendSay("#face2#Software updating...")
sm.sendSay("#face2#Update complete! Your Summon slots have increased by one!")
sm.sendSay("#face2#Chop, chop. The monster data awaits!")
sm.setQuestEx(parentID, "famimax", "1")
sm.completeQuestNoCheck(parentID)
sm.completeQuest(FAMILIAR_RORO_S_SECOND_UPDATE)
sm.dispose()
