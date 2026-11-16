# Tyrant's Castle 3rd Floor (993167660), own copy: [Heliseum] Velderoth the Traitor (38857). Velderoth waits in the
# middle of the floor while the quest still needs him beaten (q38857s brings you in).
execfile("scripts/quest/_heliseum_nova.py")

VELDEROTH = 9834323
VELDEROTH_NPC = 3001143
QUEST = 38857

if chr.getInstance() is not None and sm.hasQuest(QUEST) and not sm.isComplete(QUEST) and not sm.hasMobsInField():
    scene(VELDEROTH_NPC, BOX, "#face1#Ugh... The enemy's here. Damn it. How'd it come to this? What mistake did I...?")
    scene(VELDEROTH_NPC, BOX, "#face1#...No. No mistake. If I weren't here, I'd be a nobody.")
    scene(VELDEROTH_NPC, BOX, "#face1#All I have to do is hold out until Magnus turns the tide. When he wins, I'll be his right hand, with all the respect I deserve.")
    sm.spawnMob(VELDEROTH, -4969, 152, False)
    sm.chatScript("Get Velderoth out of the way!")
