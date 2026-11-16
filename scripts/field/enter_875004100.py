# Xuanshan Crossroad (875004100): Xiao Xiao and Mo Xuan climb back up (65934 More than a Feeling)
execfile("scripts/quest/_moxuan_story.py")
MORE_THAN_A_FEELING = 65934
LOWER_WATERFALL_PATH = 875004200

if sm.hasQuest(MORE_THAN_A_FEELING):
    line(XIAO_XIAO, "#face0#Is it just me, or are there more wild animals and Stump Spooks around?", True)
    line(MO_XUAN, "#face0#Let's take care of them on our way up.")
    sm.warp(LOWER_WATERFALL_PATH)
