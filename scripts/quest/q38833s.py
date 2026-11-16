# 38833 [Heliseum] Heliseum or Bust
EDEA = 3001150
DOWNTOWN_BLACK_MARKET = 401040000

sm.setSpeakerType(4)
sm.setSpeakerID(EDEA)
sm.sendNext("We finally made it back #bHeliseum#k! It was a hard fight, and we couldn't have done it without you!")
sm.sendSay("Well done. We couldn't have achieved such an overwhelming victory without you.")
sm.sendSay("It's not over yet. The #rSpecters#k are still stationed downtown. And our biggest concern, #rMagnus#k, is still holed up in the castle. ")
sm.sendSay("First, we plan to establish a base within the #bDowntown Black Market#k where there are relatively few Specters. Then once we've regrouped, we'll attempt to reclaim the castle. For that, we really need your help")
if sm.sendAskAccept2("So... Shall we enter downtown?"):
    sm.startQuest(parentID)
    sm.warp(DOWNTOWN_BLACK_MARKET)
sm.dispose()
