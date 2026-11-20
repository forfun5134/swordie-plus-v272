# Hejin Bay (875001010): the 30 second ship ride to Lith Harbor
SHIP_SECONDS = 30
LITH_HARBOR = 104000000
A_STORYBOOK_WORLD = 65951
sm.createClock(SHIP_SECONDS)
sm.warpLaterIfStillIn(SHIP_SECONDS * 1000, sm.getFieldID(), LITH_HARBOR)
if sm.hasQuest(A_STORYBOOK_WORLD):
    sm.setQuestEx(A_STORYBOOK_WORLD, "chk", "1")
sm.dispose()
