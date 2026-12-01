# 23961 [Black Wings] I Am a Doll with No Feelings - start (Zechtok-2000, 2154007)
# Quest.wz has no lines for this start, and nothing else gives the Energy Cartridge (4220178) the hand-in asks for.
# The next quest of the line, 23968, hands out its "new heart" (4220179) at the start in Quest.wz Act/0, and Muscat-2000
# says there "You can fill it by hunting monsters the same way you did with the Energy Cartridge", so the cartridge
# comes with this start the same way. HuntExpRecords fills record 23980 with hunting EXP.
ENERGY_CARTRIDGE = 4220178

if not sm.hasQuest(parentID) and not sm.hasQuestCompleted(parentID):
    if not sm.canHold(ENERGY_CARTRIDGE):
        sm.chat("Make room in your Etc inventory for the Energy Cartridge.")
    else:
        sm.startQuest(parentID)
        sm.giveItem(ENERGY_CARTRIDGE)
elif sm.hasQuest(parentID) and not sm.hasItem(ENERGY_CARTRIDGE) and sm.canHold(ENERGY_CARTRIDGE):
    sm.giveItem(ENERGY_CARTRIDGE)
sm.dispose()
