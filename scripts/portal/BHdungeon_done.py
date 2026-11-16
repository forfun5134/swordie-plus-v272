# Portal script BHdungeon_done.
# Black Wings Den 5 -> the Lair of the Black Wings ends: stage clear window, quest complete, then the Vertical Wire Route.
LAIR_OF_THE_BLACK_WINGS = 33136
VERTICAL_WIRE_ROUTE = 350011400
CLEAR_EXP = 4302160

sm.lockInGameUI(True, True)
sm.showClearStageExpWindow(CLEAR_EXP)
sm.completeQuest(LAIR_OF_THE_BLACK_WINGS)
sm.giveExp(CLEAR_EXP)
sm.sendDelay(3200)
sm.playExclSoundWithDownBGM("Field.img/masteryBook/EnchantSuccess", 100)
sm.blind(True, 255, 0, 0, 0, 500)
sm.sendDelay(500)
sm.lockInGameUI(False, True)
sm.warp(VERTICAL_WIRE_ROUTE, 1)
sm.dispose()
