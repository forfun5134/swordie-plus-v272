# 65952 [Theme Dungeon] Ellinel Fairy Academy: Lan Yi's call for help
execfile("scripts/quest/_moxuan_story.py")
LAN_YI = 9401283
if ask(LAN_YI, "#face3#I just got in some news. Sounds like things are worse over in Ellinel than I thought. Apparently they've sent out a whole bunch of calls for help. Would you consider helpin' 'em out?\r\n#b(* The #rEllinel Fairy Academy#b is a special theme dungeon. It has a max level of #rLv. 59#b with enemies and quest EXP suited to your level.) "):
    sm.startQuest(parentID)
sm.dispose()
