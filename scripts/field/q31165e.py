# 272000000 Crack in Time: [Silent Crusade] A Crack In Time (31165) - end. This is the map's entry script (Map.wz
# onUserEnter), so parentID is the map, not the quest: the quest was never completed here. It finishes on its record
# 31181 = 1 (Check.img infoNumber, no hand-in NPC): "As you approached the Crack in Time, you met the Goddess of Time".
execfile("scripts/quest/_silent_crusade.py")

QUEST, MET_RHINNE = 31165, 31181
if sm.hasQuest(QUEST):
    boxYou("#bThis must be what Bastille was talking about...whatever it is.", 0x11)
    boxYou("#bI...I can't believe it. Is that really the Goddess of Time?", 0x11)
    sm.setQRValue(MET_RHINNE, "1", False)
    sm.completeQuest(QUEST)
sm.dispose()
