# Xuanshan School Drill Hall (875003002) - Mo Xuan's students show their progress on the dummies (65922 Training in the Yard)
execfile("scripts/quest/_moxuan_story.py")
TRAINING_IN_THE_YARD = 65922
EXP_REWARD = 642
DUMMY_HIT = "Sound/Mob.img/9601664/Damage"
HIT_COUNT = 4
HIT_GAP = 1500

sm.lockInGameUI(True, False)
sm.forcedFlip(False)
students = scene_npcs([(TRAINING_DUMMY, -450), (XUANSHAN_DISCIPLE, -400), (TRAINING_DUMMY, -330),
                       (9401304, -280), (TRAINING_DUMMY, -210), (9401305, -160)])
sm.blind(True, 255, 0, 0, 0, 0)
sm.sendDelay(1200)
sm.blind(False, 0, 0, 0, 0, 1000)
sm.sendDelay(1400)
sm.sendDelay(1000)
line(JUNIOR_DISCIPLE, "#face0#There you are!", True)
line(MO_XUAN, "#face1#First off, show me your progress so far.")
sm.systemMessage("Press the Ctrl key to attack the training dummy.")
line(MO_XUAN, "#face1#Go!")
sm.sendDelay(1000)
sm.playSound("Sound/SoundEffWz2.img/Mukhyun/shout", 100)
for fighter in students[1::2]:
    sm.showNpcSpecialActionByObjectId(fighter, "attack", -1)
for hit in range(HIT_COUNT):
    sm.playSound(DUMMY_HIT, 80)
    sm.sendDelay(HIT_GAP)
sm.completeQuest(TRAINING_IN_THE_YARD)
sm.giveExp(EXP_REWARD)
sm.blind(True, 255, 0, 0, 0, 600)
sm.sendDelay(900)
sm.lockInGameUI(False, True)
release_npcs(students)
sm.warp(XUANSHAN_TOWN)
sm.dispose()
