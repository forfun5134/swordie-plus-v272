# Stump Town (867111001) - A Mysterious Past scene, the villagers call Chase
execfile("scripts/quest/_stellar.py")

CHIEF = 9400042
RESIDENT_ONE = 9400043
RESIDENT_TWO = 9400044
RESIDENT_THREE = 9400045
RESIDENT_FOUR = 9400046
EKA = 9400065
MYSTERIOUS_PAST = 59702
VILLAGE_ZOOM = 1400


def fadeIn():
    sm.blind(True, 255, 0, 0, 0, 0)
    sm.sendDelay(SCENE_BEAT_MS)
    sm.blind(False, 0, 0, 0, 0, SCENE_FADE_IN_MS)
    sm.sendDelay(1400)


sm.lockInGameUI(True, False)
sm.hideUser(True)
chief = sm.sendNpcController(CHIEF, 1380, 707)
sm.showNpcSpecialActionByObjectId(chief, "summon", 0)
for npc, x, y in ((RESIDENT_ONE, 1080, 640), (RESIDENT_TWO, 1530, 706), (RESIDENT_THREE, 1712, 708), (RESIDENT_FOUR, 956, 705)):
    sm.showNpcSpecialActionByObjectId(sm.sendNpcController(npc, x, y), "summon", 0)
sm.blind(True, 255, 0, 0, 0, SCENE_FADE_MS)
sm.sendDelay(SCENE_FADE_MS)
sm.zoomCamera(150, VILLAGE_ZOOM, 500, 1300, 650)
fadeIn()
sm.sendDelay(SCENE_PAUSE_MS)
scene(CHIEF, "How could someone kidnap little Tutu? Who would be so cruel?", True)
scene(RESIDENT_ONE, "This is terrible. Shouldn't we call on the hero of our village?!")
scene(CHIEF, "Yes, you should do that right away!")
scene(RESIDENT_TWO, "...Don't look at me, I fetched her last time.")
sm.sendDelay(SCENE_PAUSE_MS)
sm.blind(True, 255, 0, 0, 0, SCENE_FADE_MS)
sm.sendDelay(SCENE_FADE_MS)
sm.sendDelay(SCENE_FADE_MS)
hero = sm.sendNpcController(CHASE, 1280, 705)
sm.showNpcSpecialActionByObjectId(hero, "summon", 0)
fadeIn()
sm.sendDelay(SCENE_BEAT_MS)
scene(CHIEF, "Why did this have to happen in our village?", True)
scene(CHIEF, "Chase, brave hero of our village, our beloved Tutu has been snatched up, carried off to parts unknown!")
scene(CHASE, "#face0#Oh no! Who would kidnap poor little Toots? Have they no shame?")
scene(CHIEF, "Uh, right... Please, find our Tutu!")
scene(CHIEF, "All we saw was a strange object zooming off into the sky. They took Tutu that way...")
scene(CHIEF, "Tutu has never been out of the village. He must be terrified...")
sm.showNpcSpecialActionByObjectId(sm.sendNpcController(EKA, 1134, 687), "summon", 0)
scene(EKA, "They went that way? But that's... that's the direction of Victoria Island! Why would they take Tutu there?")
sm.sendDelay(SCENE_FADE_MS)
scene(CHASE, "Don't worry everybody! Arboren's latest and greatest gumshoe, Detective Chase, is on the case! I'll find our Toots, Chief!", True)
sm.sendDelay(SCENE_FADE_MS)
sm.showNpcSpecialActionByObjectId(hero, "fighting", -1)
sm.sendDelay(SCENE_PAUSE_MS)
sm.zoomCamera(0, 1000, 0, 2147483647, 2147483647)
sm.moveCameraBack(0)
sm.blind(True, 255, 0, 0, 0, SCENE_FADE_MS)
sm.sendDelay(SCENE_FADE_MS)
sm.completeQuestNoRewards(MYSTERIOUS_PAST)
sm.setQuestEx(CASE_PROGRESS, "3", "1")
sm.showClearStageExpWindow(FIRST_PAGE_REWARD_EXP)
sm.sendDelay(4200)
sm.hideUser(False)
sm.lockInGameUI(False, True)
sm.warp(returnMapOf(LIBRARY_MAP))
sm.dispose()
