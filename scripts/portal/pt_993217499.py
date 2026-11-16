# 993217499 east00: out of the Erda Torrent to the map the HEXA Matrix lesson was started from
HEXA_MATRIX = 38625
HENESYS = 100000000

rMap = sm.getQuestEx(HEXA_MATRIX, "rMap")
sm.warp(int(rMap) if rMap and rMap.isdigit() else HENESYS, 0)
sm.dispose()
