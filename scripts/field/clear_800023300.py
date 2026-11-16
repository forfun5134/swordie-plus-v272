# Berserk Nine-Tailed Fox : Kurama's Mind (800023300), Kurama's Fear defeated
FURY_OF_THE_NINE_TAILED_FOX = 58768
GUARDIAN_S_CAVE = 800023021

sm.showFieldEffect("monsterPark/clear", 0)
sm.playSound("Party1/Clear", 100)
sm.setQuestEx(FURY_OF_THE_NINE_TAILED_FOX, "kuraKill", "1")
sm.warpInstanceOut(GUARDIAN_S_CAVE, 0)
sm.dispose()
