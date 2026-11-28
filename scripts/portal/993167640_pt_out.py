# Tyrant's Castle 1st Floor (993167640): out to its Map.wz returnMap, the Downtown Black Market
returnMap = sm.getField().getInfo().getReturnMap()
if chr.getInstance() is not None:
    sm.warpInstanceOut(returnMap, 0)
else:
    sm.warp(returnMap, 0)
sm.dispose()
