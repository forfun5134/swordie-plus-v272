# Velderoth's Sitting Room (401053100): [Heliseum] Velderoth the Traitor (38857) opens with Velderoth bracing for the fight.
execfile("scripts/quest/_heliseum_nova.py")

VELDEROTH = 3001143
VELDEROTH_THE_TRAITOR = 38857

if sm.hasQuest(VELDEROTH_THE_TRAITOR) and not sm.isComplete(VELDEROTH_THE_TRAITOR):
    scene(VELDEROTH, BOX, "#face1#Ugh... The enemy's here. Damn it. How'd it come to this? What mistake did I...?")
    scene(VELDEROTH, BOX, "#face1#...No. No mistake. If I weren't here, I'd be a nobody.")
    scene(VELDEROTH, BOX, "#face1#All I have to do is hold out until Magnus turns the tide. When he wins, I'll be his right hand, with all the respect I deserve.")
sm.dispose()
