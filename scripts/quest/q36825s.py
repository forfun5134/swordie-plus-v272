# 36825 [Ren] Cripes Those Snipes - start
KARMAN = 3006674
VALLORA_410004100 = 410004100

sm.setSpeakerType(3)
sm.setParam(36)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(KARMAN)
sm.sendNext("#face3#Now, it's not much, but I have another job you. The fisher's guild is tired of having their nets torn up by the #bSnippy Snipes#k, and have submitted an official request. You'll need to teach the Snipes what happens when they encroach upon the city. Driving off #b30#k or so should do the trick.")
if not sm.sendAskYesNo("#face3#Head down the #bseashore#k and teach those #bSnippy Snipes#k a lesson."):
    sm.dispose()
sm.startQuest(parentID)
sm.warp(VALLORA_410004100)
sm.dispose()
