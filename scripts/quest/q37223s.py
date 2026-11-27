# Lethe story: [Lethe] Lupine Lament. Start
execfile("scripts/quest/_lethe_story.py")
HATI = 3007132
MAP_993299705 = 993299705

if sm.hasQuest(parentID):
    sm.dispose()
sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(lethe())
sm.sendNext("#face0#Vargr.\r\nIn honor of the blood shed in my name,\r\nI shall listen to what you have to say.")
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(HATI)
sm.sendSay("#face2#...")
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(lethe())
sm.sendSay("#face0#Speak now or not at all.")
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(HATI)
sm.sendSay("#face2#Well...you see, Packmaster... After we passed through the portal to Maple World...")
sm.warp(MAP_993299705)
