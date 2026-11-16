# [Silent Crusade] Leafre in Danger - end
execfile("scripts/quest/_silent_crusade.py")

LEAFRE = 240000000
LEAFRE_EXP = 6649424

boxSay(BASTILLE_SAFE_HOUSE, "You're here!")
boxYou("#bWhat is it?#k ")
if boxAsk(BASTILLE_SAFE_HOUSE, "A massive amount of monsters in Leafre are rampaging. According to our information, #bCommander Arkarium#k must be responsible. Please stop the monsters in Leafre with the Silent Crusade agents."):
    boxSay(BASTILLE_SAFE_HOUSE, "I'll send you to Leafre now. Meet Crow there and he'll guide you to your area. ")
    if sm.hasQuest(parentID):
        sm.completeQuest(parentID)
        if sm.hasQuestCompleted(parentID):
            sm.giveExp(LEAFRE_EXP)
            sm.warp(LEAFRE)
sm.dispose()
