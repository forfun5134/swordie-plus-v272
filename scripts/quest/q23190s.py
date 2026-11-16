# [Verne Mine] The Truth: Brighton sends the character to Edelstein at Night, where the quest ends
EDELSTEIN_AT_NIGHT = 993201400
BRIGHTON = 2152002
BOX_THOUGHT = 16

sm.setSpeakerType(4)
sm.setSpeakerID(BRIGHTON)
sm.sendNext("You want to know about Wonny, do you? Well... Sure, I'll tell you.")
sm.sendSay("It wasn't so much that he wanted to join the Black Wings, but when his girlfriend, #p2154004#, was taken hostage, he joined so he could keep tabs on how she was doing. ")
sm.sendSay("You may not believe me, but it's true. I have an idea. #bGo near the wall of that house at 10 PM#k. You'll be able to see #p2152018# pining for #p2154004#. You should try talking to him, too.")
sm.setParam(BOX_THOUGHT)
if sm.sendAskYesNo("#b(Wait until 10 PM, like Brighton suggested?)\r\n\r\n#b(If you accept, you will move to the relevant field.)"):
    sm.startQuest(parentID)
    sm.warp(EDELSTEIN_AT_NIGHT, 0)
sm.dispose()
