# 38850 [Heliseum] Western Castle Situation - end (Edea)
execfile("scripts/quest/_heliseum_nova.py")

edea("How did it go? What did the monsters look like? ")
edea("...No. How is Victor still creating them? He's dead!")
if askEdea("First, return to the Downtown Black Market. I have something I need to talk to you about.\n\n#e#r* You will move to the quest map automatically upon accepting.#k"):
    edea("Then I'll see you in a bit.")
    if sm.completeQuest(parentID):
        sm.giveExp(2300833)
        sm.warp(DOWNTOWN_BLACK_MARKET)
sm.dispose()
