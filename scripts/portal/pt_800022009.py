# Portal script pt_800022009.
# Grieving Grotto Corridor 3: asks if you want to go back to the Entrance to Grieving Grotto.
ENTRANCE = 800022000

sm.setSpeakerType(3)
sm.setParam(2)
if sm.sendAskAccept2("Move to #b#m800022000##k?"):
    sm.warp(ENTRANCE)
sm.dispose()
