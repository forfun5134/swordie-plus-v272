# Captain Hwang (2092001), Herb Town. [Evan] Map of Turtle Island (22587) wants the Ship Captains and Ship Krus of the
# Pirate Hideout (925110001) defeated, and nothing led there: while the quest is in progress he takes you. The NPC's
# script (hwang) was missing.
MAP_OF_TURTLE_ISLAND = 22587
PIRATE_HIDEOUT = 925110001

if sm.hasQuest(MAP_OF_TURTLE_ISLAND):
    if sm.sendAskYesNo("Those pirates are holed up in their hideout. Shall I take you there?\r\n#b(Leave by the portal to come back to Herb Town.)#k"):
        sm.warp(PIRATE_HIDEOUT, 0)
else:
    sm.sendSayOkay("The sea's been rough ever since those pirates showed up.")
sm.dispose()
