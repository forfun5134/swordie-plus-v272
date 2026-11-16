# Guild Castle : Duke Dylan Castle Lobby - the way out, back to the map the questline was entered from
STORY = 66704

origin = sm.getQuestEx(STORY, "rMap")
sm.warp(int(origin) if origin.isdigit() else sm.getField().getInfo().getReturnMap())
sm.dispose()
