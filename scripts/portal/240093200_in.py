if sm.hasQuest(31351): # [Stone Colossus] Colossal Clean Up 7: your own copy of the Heart, party or not
    sm.warpInstanceIn(240093310)
elif sm.hasQuestCompleted(31351) and sm.checkParty():
    sm.warpInstanceIn(240093300)
