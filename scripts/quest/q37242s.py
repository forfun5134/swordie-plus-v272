# [Lethe] Gold Summoner Emblem (Lv. 100, 4th job): the quest asks for the emblem, so it is given here.
if not sm.hasItem(1190579) and not sm.isEquipped(1190579):
    sm.giveItem(1190579)
sm.startQuest(parentID)
sm.completeQuest(parentID)
