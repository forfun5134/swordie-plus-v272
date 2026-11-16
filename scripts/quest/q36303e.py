# 36303 Sugar's Request - end (Sugar, Snail Park); she hands over five more shells for the boat
SNAIL_SHELL = 4000019
COUNT = 5
GIFT = 5
BOX = 37
SELF = 549
SUGAR = 1541022
PLAYER = 1541034 if chr.getAvatarData().getAvatarLook().getGender() == 1 else 1541033

if not sm.hasItem(SNAIL_SHELL, COUNT):
    sm.dispose()
sm.setSpeakerType(3)
sm.setParam(BOX)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(SUGAR)
sm.sendNext("#face2#I knew you could do it! Here, take these ones.")
sm.setParam(SELF)
sm.setInnerOverrideSpeakerTemplateID(PLAYER)
sm.sendSay("#face0#Huh? What am I supposed to do with these?")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SUGAR)
sm.sendSay("#face1#Well, I need 10 to get on the boat, and I already found enough on my end.")
sm.giveItem(SNAIL_SHELL, GIFT)
sm.completeQuest(parentID)
sm.dispose()
