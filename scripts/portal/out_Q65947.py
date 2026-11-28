# Xuanshan Mountain Vantage (875004900): the way on once Yun Wu is beaten (65947 Yun Wu's Betrayal), as the map's enter script does
YUN_WU_S_BETRAYAL = 65947
HEJIN_DOCKS = 875003034
if sm.getFieldID() == 875004900 and sm.hasQuest(YUN_WU_S_BETRAYAL):
    sm.warp(HEJIN_DOCKS)
sm.dispose()