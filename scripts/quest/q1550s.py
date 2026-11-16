# 1550 [Lion King's Castle] Among the Tundra - start
execfile("scripts/quest/_lion_castle.py")

DESOLATE_MOOR = 211060000

start_and_move(LION_CASTLE_J, "This is J from the Resistance, calling for backup. I'm on a #bmission for the Alliance, investigating Lion King's Castle in the Land of Winter#k. Any available Alliance members, meet up with me at #bDesolate Moor#k in El Nath. \r\n\r\n#b#e(You will move to the relevant field automatically upon accepting.) ", parentID, DESOLATE_MOOR)
sm.dispose()
