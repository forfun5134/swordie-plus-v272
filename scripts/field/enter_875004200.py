# Lower Waterfall Path (875004200): the Spotted Shanbeasts (65934 More than a Feeling)
execfile("scripts/quest/_moxuan_story.py")
MORE_THAN_A_FEELING = 65934
WATERFALL_SCENE = 875003014

if sm.hasQuest(MORE_THAN_A_FEELING):
    line(XIAO_XIAO, "#face5#Look! Spotted Shanbeasts!", True)
    line(MO_XUAN, "#face0#What are they doing here?")
    line(XIAO_XIAO, "#face0#I don't know, but we should get rid of them!")
    sm.warp(WATERFALL_SCENE)
