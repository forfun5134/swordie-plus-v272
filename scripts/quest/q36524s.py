# 36524 Time Temple fog: start, the Gate to the Future dream
BOX_FLIP = 57
QUEST_36524 = 36524
THREE_DOORS_DREAM = 993166435

sm.setSpeakerType(3)
sm.setParam(BOX_FLIP)
sm.setColor(1)
if sm.sendAskAccept2("#fc0xFFbfbfbf#(Let's follow Eckhart to the Gate to the Future.)\r\n\r\n#b(* If you accept, you will be moved to investigate the Gate to the Future.)#k"):
    sm.setQuestEx(QUEST_36524, "dream", "0")
    sm.warp(THREE_DOORS_DREAM)
sm.dispose()
