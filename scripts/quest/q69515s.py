# 69515 [Quanah] A Strange Sidetrack
BOX_FLIP = 57
BOX_FLIP_CLOSEABLE = 56
WORLD_LEAP_ZONE = 693100016

sm.setSpeakerType(3)
sm.setParam(BOX_FLIP)
sm.setColor(1)
sm.sendNext("#fc0xFFbfbfbf#(Where am I? I don't sense danger, but it's...weird.)")
sm.sendSay("#fc0xFFbfbfbf#(Inspectors... Althea... The Inspector General... This seems like the headquarters of some kind of organization, but I've never heard of it.)")
sm.setParam(BOX_FLIP_CLOSEABLE)
if not sm.sendAskYesNo("#fc0xFFbfbfbf#(Before anything else, I'd better figure out how I ended up here.)\r\n\r\n#b(* Accept to move to the cutscene.)"):
    sm.dispose()
sm.warp(WORLD_LEAP_ZONE)
sm.dispose()
