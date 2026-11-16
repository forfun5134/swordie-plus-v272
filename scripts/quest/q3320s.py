# 3320 [Magatia's Secret] What Parwen Knows
PARWEN = 2111006
DR_DE_LANG_S_LAB = 926120200

sm.setSpeakerType(4)
sm.setSpeakerID(PARWEN)
sm.sendNext("Oh, welcome! You've done a wonderful job of clearing up my little boredom problem. Now then, you wanted to know about that one alchemist, yes?")
sm.sendSay("Well, the thing about that is... He was never particularly memorable, you see. What I'm trying to say here is, well, I forgot.")
if sm.sendAskAccept2("I suggest you just go and find that person yourself. See with your own eyes!\r\n\r\n#b#e(If you accept, you'll travel there immediately.)#n#k"):
    sm.startQuest(parentID)
    sm.warp(DR_DE_LANG_S_LAB)
sm.dispose()
