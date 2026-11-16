# 32638 [Grand Athenaeum] Omen Piece - end
PARAM_5 = 5
PARAM_17 = 17
MARS = 2510010
GREAT_TEMPLE_ROOF = 302090400

sm.setSpeakerType(3)
sm.setParam(PARAM_5)
sm.setInnerOverrideSpeakerTemplateID(MARS)
sm.sendNext("Yes? Are you looking for the Master?")
sm.sendSay("I told you, don't go disturbing him unless it's very important! And it's NEVER very important!")
sm.sendSay("Ahem, er... Please be more mindful next time. The Master is on the roof of the temple. And remember, don't-")
sm.setParam(PARAM_17)
sm.sendSay("-Touch anything, got it. (Jeez, what a pain! I'd better just get to the rooftop.)")
sm.warp(GREAT_TEMPLE_ROOF)
sm.dispose()
