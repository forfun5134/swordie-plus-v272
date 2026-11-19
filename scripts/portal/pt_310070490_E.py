# Black Heaven Maze 7's east exit (east00) leads into the Core Entrance, whose out00 leads back to it.
MAZE_7 = 310070490
CORE_ENTRANCE = 350060300
CORE_ENTRANCE_OUT = 2

if sm.getFieldID() == MAZE_7:
    sm.warp(CORE_ENTRANCE, CORE_ENTRANCE_OUT)
sm.dispose()
