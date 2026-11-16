# 23121 Water Trade - start
execfile("scripts/quest/_edelstein_resistance.py")

WATER_TANK = 4032744

line(SURL, "#face0#Ah, I'm glad you stopped by. I have enough water to support my 'nap' habit, so I agreed to sell some. ", True)
if accept(SURL, SURL, "#face0#But there are so many 'roaches' around, it's tough for me to deliver the water. Can you help?"):
    if not sm.hasItem(WATER_TANK) and not sm.canHold(WATER_TANK):
        sm.dispose()
    # the tank comes before the quest start, as in GMS; never a second one
    if not sm.hasItem(WATER_TANK):
        sm.giveItem(WATER_TANK, 1)
    begin(parentID)
    if not sm.hasQuest(parentID):
        sm.dispose()
    if sm.getQRValue(23131) == "1":
        # a fresh acceptance replays the ambush, also after forfeiting the quest
        sm.setQRValue(23131, "0", False)
    line(SURL, "#face0#I sell water to regions far from here. You'll need to take an airship to get there. Since I was already paid, you just have to deliver the water. ", True, BOX)
    line(SURL, "#face0#Please deliver the water to #b#p2150008##k at the #b#m310000010##k.", param=BOX)
sm.dispose()
