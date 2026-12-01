# Hidden Street: Near the Arm of the Colossus (924030007), where handing in [Stone Colossus] Colossal Clean Up 4
# sends you (Quest.wz 31348 Act transferField). GMS 272.3 capture Stone-Colossus-04 (2026-11-24): the earthquake scene
# with Valerie, then Stone Colossus Arm with the Stone Colossus (240092101), where Clean Up 5 starts.
# Not done here: GMS also has Valerie in the scene (a local NPC with "summon") and two client effects (field effects
# 0x24 and the direction event 28) whose meaning isn't known.
VALERIE = 2210015
ARM = 240092101

sm.setQRValue(31358, "on", False)
sm.lockInGameUI(True, False)
sm.blind(1, 255, 0, 0, 0, 0)
sm.zoomCamera(0, 1500, 0, -173, 30)
sm.forcedFlip(True)
sm.sendDelay(1000)
sm.blind(0, 0, 0, 0, 0, 800)
sm.sendDelay(1000)
sm.sendDelay(2000)
sm.showEffect("Effect/OnUserEff.img/emotion/oh", 0, 0, 0, 0, 0, True, 0)
sm.sendDelay(1000)
sm.forcedFlip(False)
sm.setSpeakerType(3)
sm.setColor(1)
sm.setParam(37)
sm.setInnerOverrideSpeakerTemplateID(VALERIE)
sm.sendNext("A-Ah! The land's moving like a stormy sea!")
sm.sendSay("Is this what they call an earthquake? It's even worse than the last one I felt!")
sm.setParam(57)
sm.sendSay("Look over there!")
sm.setParam(37)
sm.setInnerOverrideSpeakerTemplateID(VALERIE)
sm.sendSay("What's that flowing out of the Stone Colossus?!")
sm.zoomCamera(0, 1000, 2000, 590, -100)
sm.sendDelay(4000)
sm.sendDelay(2000)
sm.sendNext("That energy feels even more evil than before!")
sm.sendSay("Hurry, talk to the Stone Colossus!")
sm.lockInGameUI(False, False)
sm.setQRValue(31358, "di", "1")
sm.warp(ARM)
sm.dispose()
