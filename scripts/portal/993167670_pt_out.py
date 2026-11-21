# Tyrant's Throne (993167670): out to its Map.wz returnMap, Heliseum Heights Entry
returnMap = sm.getField().getInfo().getReturnMap()
if chr.getInstance() is not None:
    sm.warpInstanceOut(returnMap, 0)
else:
    sm.warp(returnMap, 0)
sm.dispose()
