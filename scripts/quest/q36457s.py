# 36457 A Much-Needed Break - Kimu, Knights Test Site 2: potions
POTION = 2000059
POTION_COUNT = 100
BOX_CLOSEABLE = 36
KIMU = 1541140

sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(KIMU)
sm.sendNext("#face0#You've come a long way, and there's not much farther to go.")
sm.sendSay("#face0#But don't let your guard down yet.")
sm.sendSay("#face0#That said, you'll want to take a breather before we start again.")
sm.sendSay("#face0#Of course, potions are always great for that, as far as your HP and MP are concerned.")
sm.sendSay("#face0#Here, have some.")
sm.giveItem(POTION, POTION_COUNT)
sm.completeQuestNoCheck(parentID)
sm.avatarOriented("UI/tutorial.img/202504UI/Inventory")
sm.dispose()
