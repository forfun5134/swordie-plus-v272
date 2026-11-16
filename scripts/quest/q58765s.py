# 58765 [Mushroom Shrine Tales] The Fight for Fox-Justice - start
BOX_FLIP = 57
BOX = 37
IZUNA = 9111007
FIRE_RACCOON_FINANCE_ENTRANCE = 800023140

sm.setSpeakerType(3)
sm.setParam(BOX_FLIP)
sm.setColor(1)
sm.sendNext("It looks like no one's attempted to go after the Legendary Cherry... But I think I made a good impression on the Fox Yokai.")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(IZUNA)
sm.sendSay("#face1#Whatever, everybody's happy! Next you should spend some time listening to their troubles.")
sm.setParam(BOX_FLIP)
sm.sendSay("Troubles?")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(IZUNA)
sm.sendSay("#face0#Certain Humans have tried to hunt us for our fur on many occasions... We don't know who's put them up to it, but we're sharpening our claws for battle!")
sm.setParam(BOX_FLIP)
sm.sendSay("Hmm... I see.")
sm.warpInstanceIn(FIRE_RACCOON_FINANCE_ENTRANCE, 0)
sm.dispose()
