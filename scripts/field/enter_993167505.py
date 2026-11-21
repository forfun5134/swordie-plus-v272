# 993167505 Ereve Conference Pavilion: the Alliance meeting that ends [Heliseum] Alliance of Two Worlds (38860).
execfile("scripts/quest/_heliseum_nova.py")

NEINHEART = 3001120
EDEA_SCENE = 3001125
CYGNUS = 3001137
ATHENA_PIERCE = 3001138
CLAUDINE = 3001139
QUEST = 38860

if sm.hasQuest(QUEST) and not sm.hasQuestCompleted(QUEST):
    scene(NEINHEART, SCENE_BOX_WIDE, "#face0#...Now, #bthe union between the Alliance and the Nova has been confirmed#k. I look forward to working with you, Edea.")
    scene(EDEA_SCENE, BOX, "#face0#As do I.")
    scene(ATHENA_PIERCE, BOX, "#face1#I'm so glad people from different worlds are coming together over a shared goal.")
    scene(CLAUDINE, BOX, "#face0#It's definitely interesting. But is it really wise for us to form a new alliance now? We're already overwhelmed with the Black Mage...")
    scene(EDEA_SCENE, BOX, "#face0#I understand your concern. We'd been isolating ourselves so as not to increase the number of enemies. But...in the end, #rthat wasn't the right answer#k. ")
    scene(EDEA_SCENE, BOX, "#face0#The #bworlds are connected#k and influencing each other. Once this begins, the flow of the worlds cannot be stopped. ")
    scene(CYGNUS, SCENE_BOX_WIDE, "#face0#We must face a powerful enemy called the #rBlack Mage#k. And I hear the Nova has an enemy named #rGerand Darmoor#k. ")
    scene(CYGNUS, SCENE_BOX_WIDE, "#face0#In the end, wouldn't gathering more forces be the only way to protect us from enemies? That's what I think. ")
    scene(EDEA_SCENE, BOX, "#face0#We reclaimed Heliseum thanks to the help of many people.")
    scene(CYGNUS, SCENE_BOX_WIDE, "#face0#I hope this alliance will be a blessing for our future. ")
    scene(CYGNUS, SCENE_BOX_WIDE, "#face0#I believe that #h0# will be the lynchpin of this alliance. ")
    sm.completeQuest(QUEST)
sm.warp(DOWNTOWN_BLACK_MARKET)
sm.dispose()
