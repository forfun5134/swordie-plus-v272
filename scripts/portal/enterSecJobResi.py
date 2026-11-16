# 223010100
WILD_HUNTER_REVENGE = 23024
TEMPORARY_AIRPORT = 931000110
WATER_TRADE = 23121
WATER_TRADE_RECORD = 23131
DANGER_AIRPORT = 931000420

if sm.hasQuest(WILD_HUNTER_REVENGE):
    sm.warp(TEMPORARY_AIRPORT)
elif sm.hasQuest(23023) or sm.hasQuest(23025) or sm.hasQuest(23162): # 2nd job advancement for Resistance
    sm.warpInstanceIn(931000100, 1)
elif sm.hasQuest(WATER_TRADE) and sm.getQRValue(WATER_TRADE_RECORD) != "1":
    # This solo encounter sets the extra completion requirement; the normal airport cannot do so.
    sm.systemMessage("Thieves have attacked! Defeat all the thieves and then go see Ace the Pilot.")
    sm.warpInstanceIn(DANGER_AIRPORT, 1)
    sm.setInstanceTime(10 * 60, 310000000)
    # The map supplies its thieves and Ace. Defeated thieves must not respawn.
    sm.getField().generateMobs(True)
    sm.getField().setRespawn(False)
else:
    sm.warp(310000010, 1)
