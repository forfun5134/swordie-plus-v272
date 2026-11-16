# 36458 Combat Technique - Kiku, Knights Test Site 2: three Quick Tinos drop Tino Feathers
MOB = 8645286
MOB_Y = 80
MOB_SPOTS = (-330, -230, 160)
BOX_CLOSEABLE = 36
KIKU = 1541142

sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(KIKU)
sm.sendNext("#face0#Had enough of a break? Good. Let's move on to the next Trial.")
sm.sendSay("#face0#We'll test your combat skills AND your observational skills. Battle is fluid, and a knight needs to react quickly.")
sm.sendSay("#face0#Use your skills to defeat the approaching monsters, then collect the items they drop.")
sm.sendSay("#face0#Press the Z hotkey to pick things up. To set your skills, press the K hotkey and open the skill window.")
sm.avatarOriented("UI/tutorial.img/cygnus2022/1")
if sm.sendAskAccept2("#face0#Are you ready? "):
    sm.startQuest(parentID)
    sm.avatarOriented("UI/tutorial.img/202504UI/quickSlot")
    for x in MOB_SPOTS:
        sm.spawnMob(MOB, x, MOB_Y, False)
sm.dispose()
