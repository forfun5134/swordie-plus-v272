# 931000001 Neglected Rocky Mountain: the hide-and-seek start, as GMS 272.3 plays it (packet capture
# resistance-opening, 2026-11-27): the guide sign off, two thoughts, Cutie hiding at the left end (the map's life has
# the other kids but not her), the guide sign back on and "Find the kids!".
CUTIE = 2159015
BOX_FLIP = 57

sm.setMapTaggedObjectSmoothVisible("guide", False, 0, 0)
sm.lockInGameUI(True, False)
sm.blind(True, 255, 0, 0, 0, 0)
sm.zoomCamera(0, 1500, 0, -153, 17)
sm.sendDelay(1200)
sm.blind(False, 0, 0, 0, 0, 1000)
sm.sendDelay(1200)
sm.setSpeakerType(3)
sm.setParam(BOX_FLIP)
sm.setColor(1)
sm.sendNext("#fc0xFFbfbfbf#(Kids sure are pushy.)")
sm.sendSay("#fc0xFFbfbfbf#(Oh, well. Guess I should get to it.)")
sm.sendDelay(100)
sm.showFadeTransition(1000, 0, 3000)
sm.zoomCamera(0, 1000, 0, 2147483647, 2147483647)
sm.releaseCamera(0)
sm.sendDelay(300)
sm.removeOverlapScreen(1000)
cutie = sm.sendNpcController(CUTIE, -407, 23)
sm.showNpcSpecialActionByObjectId(cutie, "summon", 0)
sm.setMapTaggedObjectSmoothVisible("guide", True, 0, 0)
sm.lockInGameUI(False, True)
sm.textEffectAsGms("#fnArial##fs25#Find the kids!\n", [10, 3000, 4, 0, -80, 1, 4, 1, 800, 1000])
sm.createQuestWithQRValue(23007, "")
sm.dispose()
