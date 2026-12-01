# Where the Mind Blooms (993301700), Pt_Out and Pt_Out1: back to the map the Event List entry was used in, after GMS
# v272's question (AskYesNo, speaker type 3, param 2).
sm.setSpeakerType(3)
sm.setParam(2)
sm.setColor(0)
if sm.sendAskYesNo("Do you really want to leave?\n#r#e(* You will return to your previous location.)#n#k"):
    sm.warp(sm.getReturnField(), 0)
sm.dispose()
