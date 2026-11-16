# 993167504 Temporary Treatment Room: Piston tells what Velderoth did; [Heliseum] Three Keys (38853) starts here.
execfile("scripts/quest/_heliseum_nova.py")

PISTON = 3001126
EDEA_SCENE = 3001125
DOWNTOWN_BLACK_MARKET = 401040000
QUEST = 38853

if sm.hasQuestCompleted(38852) and not sm.hasQuest(QUEST) and not sm.hasQuestCompleted(QUEST):
    scene(PISTON, BOX, "#face0#Oh, Edea! I can't believe you came all the way here! ")
    scene(EDEA_SCENE, SCENE_BOX_WIDE, "#face0#What happened? Were there too many enemies?")
    scene(PISTON, BOX, "#face0#Not too many, no. But there was one we didn't expect... #rVelderoth#k. ")
    scene(EDEA_SCENE, SCENE_BOX_WIDE, "#face0#The knight who left Pantheon. He's with Magnus now?")
    scene(PISTON, BOX, "#face0#Unfortunately, yes. Velderoth used to be an ambitious young man, always focused on his strength. Now he's even stronger. I underestimated him, and look what happened to me.")
    scene(PISTON, BOX, "#face0#He's more than an ordinary soldier for Magnus. It seems he's taken on Edea's old job. The #rthird guardian#k. ")
    scene(EDEA_SCENE, SCENE_BOX_WIDE, "#face0#That's... bad on multiple levels. ")
    scene(EDEA_SCENE, SCENE_BOX_WIDE, "#face0#Piston, go get yourself patched up. Let the rest of us work on a plan.")
    scene(PISTON, BOX, "#face0#I'm sorry I can't help you... ")
    scene(EDEA_SCENE, SCENE_BOX_WIDE, "#face0#You're wounded. Don't worry about it. Rest well. ")
    sm.startQuest(QUEST)
    sm.setQuestEx(QUEST, "dir", "1")
    sm.warp(DOWNTOWN_BLACK_MARKET)
sm.dispose()
