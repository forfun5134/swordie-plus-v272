# 65937 Everything Changed: Feng calls Mo Xuan over, the Back Alley scene completes it
execfile("scripts/quest/_moxuan_story.py")
BACK_ALLEY = 875003020
FENG = 9401278
line(FENG, "#face0#Ah, there you are. ", True, param=BOX_CLOSEABLE)
line(FENG, "#face0#Come over here.", param=BOX_CLOSEABLE)
sm.warp(BACK_ALLEY)
sm.dispose()
