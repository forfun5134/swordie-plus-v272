# 1578 [Azwan] The False Elixir 2
GARDIN = 2181000
ARIANT_MARKET_BACK_ALLEY = 926200011

sm.setSpeakerType(4)
sm.setSpeakerID(GARDIN)
sm.sendNext("So the ghosts of Azwan have agreed to help us, and Hilla is already on the loose in Maple World. You've hit the information jackpot! #bI've got to tell the Alliance to keep a lookout for Hilla#k. ")
sm.sendSay("When I sent you off to look into those grave robbers, I never thought you'd find all this. I'll send some knights to investigate Azwan. But, boy am I glad you're on our side.")
sm.sendSay("Anyway, I'm still confused about this Elixir of Everlasting Youth business. While you were gone, we got word that the Elixir of Everlasting Youth had shown up in Ariant's markets.")
sm.sendSay("We looked into it and found out that #rsomething like the Elixir of Everlasting Youth#k really was traded there. But if what you said is true, what's really going on here?")
if sm.sendAskAccept2("Mind if I ask you to go get this elixir thing from Ariant? We already know where it is, you just need to go get it. So, you in?\r\n\r\n#b#e(If you accept, you will automatically move to the Marketplace back alley.)#n#k"):
    sm.startQuest(parentID)
    if sm.hasQuest(parentID):
        sm.warpInstanceIn(ARIANT_MARKET_BACK_ALLEY, 0)
sm.dispose()
