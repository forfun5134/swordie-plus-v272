# 36454 Empress's Gift - Kinu, Knights Test Site 1: the Feathered Noblesse Hat
FEATHERED_NOBLESSE_HAT = 1003769
BOX_CLOSEABLE = 36
SELF_CLOSEABLE = 548
PLAYER = 1541178
KINU = 1541143

if not sm.canHold(FEATHERED_NOBLESSE_HAT):
    sm.sendSayOkay("Please free 1 equipment tab slot.")
    sm.dispose()
sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(KINU)
sm.sendNext("#face0#Hi. I'm Kinu, one of your Trial instructors. Congratulations on passing the fitness test.")
sm.sendSay("#face0#We'll start the next test right now.")
sm.sendSay("#face0#Ha, were you hoping for a rest first?")
sm.sendSay("#face0#Actually, before we start, I do have something to give you.")
sm.setParam(SELF_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(PLAYER)
sm.sendSay("#face2#Me?")
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(KINU)
sm.sendSay("#face0#The Empress asked me to hand these out to the applicants today.")
sm.startQuest(parentID)
sm.giveItem(FEATHERED_NOBLESSE_HAT)
sm.sendSay("#face0#Do you know how to equip items? Open the Equip tab, equip the item, and talk to me again.")
sm.avatarOriented("UI/tutorial.img/202504UI/equip")
sm.dispose()
