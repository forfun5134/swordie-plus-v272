# [Silent Crusade] Conspiracy - end
execfile("scripts/quest/_silent_crusade.py")

boxYou("#bI'd better hurry and tell Bastille about this!")
if sm.hasQuest(parentID):
    sm.completeQuest(parentID)
sm.dispose()
