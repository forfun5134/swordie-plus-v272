# Explorer Cutscene : Altaire Camp (993166032), Tess's Past (36332): Tess finds half of the brand on
# his face.
SUSPICIOUS_ADVENTURER = 36331
TESS_S_PAST = 36332
BRANDED_TESS = 1541073
BOX = 37
TESS = 1541023
EDGE_OF_THE_FOREST_2 = 993166040

if not sm.hasQuestCompleted(SUSPICIOUS_ADVENTURER) or sm.hasQuestCompleted(TESS_S_PAST):
    sm.dispose()
sm.lockInGameUI(True, False)
sm.removeAdditionalEffect()
sm.blind(True, 255, 0, 0, 0, 0)
sm.hideUser(True)
tess2 = sm.sendNpcController(BRANDED_TESS, 76, 68)
sm.showNpcSpecialActionByObjectId(tess2, "summon", 0)
sm.setNpcAlphaByObjectId(tess2, 0, 10)
sm.zoomCamera(0, 2000, 0, -349, 121)
sm.sendDelay(1000)
sm.blind(True, 255, 0, 0, 0, 0, 2)
sm.sendDelay(1200)
sm.blind(False, 0, 0, 0, 0, 1000)
sm.sendDelay(1400)
sm.zoomCamera(4000, 2000, 4000, -56, 121)
sm.sendDelay(2500)
sm.moveNpcByObjectId(tess2, True, 110, 150)
sm.setNpcAlphaByObjectId(tess2, 255, 500)
sm.sendDelay(1500)
sm.showNpcSpecialActionsByObjectId(tess2, ["special2", "special4"], [1, -1])
sm.sendDelay(1500)
sm.sendDelay(1000)
sm.setSpeakerType(3)
sm.setParam(BOX)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(TESS)
sm.playExclSoundWithDownBGM("Voice6.img/adventure/33/16", 100)
sm.sendNext("#face5#My heart's burning, just like Father said. But the brand... we only each have half of it.")
sm.playExclSoundWithDownBGM("Voice6.img/adventure/33/17", 100)
sm.sendSay("#face5#Did the curse split somehow?")
sm.zoomCamera(5000, 2000, 5000, -56, 215)
sm.sendDelay(2500)
sm.blind(True, 255, 0, 0, 0, 1500)
sm.sendDelay(2000)
sm.lockInGameUI(False, True)
sm.sendNpcController(tess2, False)
sm.warp(EDGE_OF_THE_FOREST_2)
sm.dispose()
