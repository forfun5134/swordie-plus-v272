# 65944 Panic in Hejin: Xiao Xiao sends Mo Xuan to the Hejin Outskirts
execfile("scripts/quest/_moxuan_story.py")
HEJIN_OUTSKIRTS = 875004500
if ask(XIAO_XIAO, "#face4#Be careful, but also... go kick some butt!\r\n\r\n#r(* If you accept, you'll travel to the quest map.)"):
    sm.startQuest(parentID)
    sm.warp(HEJIN_OUTSKIRTS)
sm.dispose()
