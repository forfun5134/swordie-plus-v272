# Henesys (867111002) - Where's Tutu? scene, Chase plans the fliers
execfile("scripts/quest/_stellar.py")

FORT = 9400063
FLIER_MAP = 867111050

sm.lockInGameUI(True, False)
sm.hideUser(True)
hero = sm.sendNpcController(CHASE, 5536, 438)
sm.showNpcSpecialActionByObjectId(hero, "summon", 0)
fort = sm.sendNpcController(FORT, 5736, 438)
sm.showNpcSpecialActionByObjectId(fort, "summon", 0)
sm.sendDelay(SCENE_BEAT_MS)
scene(CHASE, "#face2#Henesys is a big place. If anyone in Victoria Island saw where our frog-nappers went, this is as good a place to start as any!", True)
scene(CHASE, "The first thing to do when any person or animal goes missing, is to post fliers!")
scene(CHASE, "I'll post the fliers in the busiest sections of Henesys to fish up an informant, and find the bad guys. Then POW, bop, case solved!")
scene(CHASE, "It's time for Detective Chase to put her arts-and-crafts skills to good use!")
sm.sendDelay(SCENE_BEAT_MS)
sm.moveNpcByObjectId(hero, True, 100, 100)
sm.sendDelay(SCENE_PAUSE_MS)
scene(PLAYER, "Hmm... the entry ends with posting fliers in Henesys. Maybe if I follow in her footsteps, it will reveal the next diary page?", True)
scene(PLAYER, "I guess I'm going to Henesys!")
sm.sendDelay(SCENE_BEAT_MS)
sm.hideUser(False)
sm.lockInGameUI(False, True)
sm.sendNpcController(hero, False)
sm.sendNpcController(fort, False)
sm.warp(FLIER_MAP)
sm.dispose()
