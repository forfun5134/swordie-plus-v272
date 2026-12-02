# Chest of Wisdom (3006337), Shangri-La (410007020) - A Lantern for a Friend (38414)
# The quest: "the necessary materials can be obtained from #p3006337# in #m410007020#" (Quest.wz QuestInfo), and
# nothing else gives them. The chest is a Merchant in Npc.wz with no shop stock here, so while the quest is active it
# hands over whichever of the three materials the character is missing (whether GMS charged for them is unknown).
LANTERN = 38414
MATERIALS = (4037168, 4037169, 4037170)  # Finely Embroidered Fabric, Bamboo Ribbing, Used Candle

if sm.hasQuest(LANTERN):
    missing = [item for item in MATERIALS if not sm.hasItem(item)]
    if missing and not all(sm.canHold(item, 1) for item in missing):
        sm.chat("Make room in your Etc inventory.")
    else:
        for item in missing:
            sm.giveItem(item)
else:
    line = sm.getRandomNpcDefaultLine(parentID)
    if line is not None:
        sm.sendSayOkay(line)
sm.dispose()
