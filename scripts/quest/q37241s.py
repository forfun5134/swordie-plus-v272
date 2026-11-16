# [Lethe] Silver Summoner Emblem (Lv. 60, 3rd job): the quest asks for the emblem, so it is given here.
if not sm.hasItem(1190578) and not sm.isEquipped(1190578):
    sm.giveItem(1190578)
sm.startQuest(parentID)
sm.completeQuest(parentID)
