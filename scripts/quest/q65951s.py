# 65951 A Storybook World: Feng's farewell
execfile("scripts/quest/_moxuan_story.py")
FENG = 9401278
line(FENG, "#face0#That does it for business. Time to weigh anchor!", True, param=BOX_CLOSEABLE)
line(FENG, "#face0#Our ticket out of here is just down the pier, and we don't want to miss it!", param=BOX_CLOSEABLE)
sm.startQuest(parentID)
sm.dispose()
