# Ace (2159202), the Water Trade ambush in Danger! Makeshift Airport (931000420).
execfile("scripts/quest/_edelstein_resistance.py")

WATER_TRADE = 23121
WATER_TRADE_RECORD = 23131
WATER_TANK = 4032744
DANGER_AIRPORT = 931000420
NORMAL_AIRPORT = 310000010

if sm.getFieldID() != DANGER_AIRPORT:
    sm.dispose()

if not sm.hasQuest(WATER_TRADE):
    sm.warpInstanceOut(NORMAL_AIRPORT, 1)
elif not sm.hasMobsInField() and sm.hasItem(WATER_TANK):
    line(ACE, "#face0#You took care of the thieves! Thanks. What? You want to trade for water? Hold on a moment. Let me clear things up first.", True, BOX)
    # Preserve the tank for the real hand-in to Ace (2150008) in the normal airport.
    sm.setQRValue(WATER_TRADE_RECORD, "1", False)
    sm.warpInstanceOut(NORMAL_AIRPORT, 1)
sm.dispose()
