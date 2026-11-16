# 38822 [Heliseum] Restoring the Blue Dragon Cannon
EDEA = 3001000

sm.setSpeakerType(4)
sm.setSpeakerID(EDEA)
sm.sendNext("Did you get the instructions to restore the Blue Dragon Cannon? Haha... Great job! I knew you could convince that old codger to give them up.")
sm.sendSay("Yes, I used to be Eurenth's student. #bBut I lost a lot of respect for him back when he started neglecting his duties as great sage.#k")
sm.sendSay("Anyway, shall we start restoring the Blue Dragon Cannon?")
sm.completeQuestNoRewards(parentID)
sm.giveExp(855040)
sm.dispose()
