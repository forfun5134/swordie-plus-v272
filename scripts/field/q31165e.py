# 272000000 Crack in Time: [Silent Crusade] A Crack In Time - end
execfile("scripts/quest/_silent_crusade.py")

boxYou("#bThis must be what Bastille was talking about...whatever it is.", 0x11)
boxYou("#bI...I can't believe it. Is that really the Goddess of Time?", 0x11)
if sm.hasQuest(parentID):
    sm.completeQuest(parentID)
sm.dispose()
