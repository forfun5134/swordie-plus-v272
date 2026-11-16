# 36526 Empress fallen: start
BOX_FLIP = 57
EREVE_SCENE = 993166438

sm.setSpeakerType(3)
sm.setParam(BOX_FLIP)
sm.setColor(1)
if sm.sendAskAccept2("#fc0xFFbfbfbf#(The Empress, fallen? I can't believe it. Is it something to do with the black fog? Let's get back to Ereve, on the double.)\r\n\r\n#b(* If you accept, you will moved to Ereve, which is now covered in black fog.)#k"):
    sm.warp(EREVE_SCENE)
sm.dispose()
