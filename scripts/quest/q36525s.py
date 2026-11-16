# 36525 Gate to the Future: start
BOX_FLIP_CLOSEABLE = 56
BOX_FLIP = 57
GATE_TO_THE_FUTURE_SCENE = 993166436

sm.setSpeakerType(3)
sm.setParam(BOX_FLIP_CLOSEABLE)
sm.setColor(1)
sm.sendNext("Eckhart!")
sm.setParam(BOX_FLIP)
if sm.sendAskAccept2("#fc0xFFbfbfbf#(I have to go through the Gate to the Future and save Eckhart.)\r\n\r\n#b(* If you accept, you will enter the Gate to the Future.)#k"):
    sm.warp(GATE_TO_THE_FUTURE_SCENE)
sm.dispose()
