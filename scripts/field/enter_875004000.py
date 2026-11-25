# Xuanshan School Drill Hall (875004000): the sparring match with Xiao Xiao (65924 Xuan vs. Xiao); beating her goes
# to the scene after the match
execfile("scripts/quest/_moxuan_story.py")
XIAO_XIAO_MOB = 9601665
XUAN_VS_XIAO = 65924
DRILL_HALL_SCENE = 875003004

if sm.hasQuest(XUAN_VS_XIAO):
    if not sm.isComplete(XUAN_VS_XIAO):
        open_quest_map(XUAN_VS_XIAO, [(XIAO_XIAO_MOB, -420, 337)], [(XIAO_XIAO, "#face0#Don't go easy on me!")])
        sm.waitForMobDeath()
    sm.warp(DRILL_HALL_SCENE)
sm.dispose()
