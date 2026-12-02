# 910310508, where [Kerning Tower] Winning the Debut Spot (34420) sends the player when it is accepted (Act.img
# transferField): the preliminary text vote. The map has no portal and no life (Map.wz) and this entry script
# (onUserEnter) was missing, so the quest stranded the player here. The quest completes on record 34436 vote = 1
# (Check.img), "1st in the preliminary text vote". The vote itself is run by GMS's servers and isn't in the client
# data, so it is skipped: the player is counted 1st and goes back to the map's return map.
if sm.hasQuest(34420):
    sm.setQRValue(34436, "vote", "1")
sm.warp(103041001, 0)
