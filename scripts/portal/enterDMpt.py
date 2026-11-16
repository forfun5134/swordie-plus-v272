# 910600101 Hidden Path (east of the Golem's Temple Entrance), in00: Puppeteer's Hidden Cave, for Touch of Chaos
# (Hayato 57129), where Akechi Mitsuhide meets the Black Wings.
if sm.hasQuest(57129):
    sm.warpInstanceIn(807050001, 0)
else:
    sm.chat("The cave is empty.")
sm.dispose()
