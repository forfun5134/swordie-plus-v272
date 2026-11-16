# id 331001130 (Hideout : Training Room 3), field 331001130
# The third room: the attack skills. Jay switches the psy-limiter to Tier 1, which is Kinesis's 1st job.
JAY = 1531001
FIRST_JOB = 14200
PAWN_CHESS_PIECE = 1353200
PSYCHIC_FORCE = 142001000
SKILL_WINDOW = 3
sm.lockInGameUI(True, False)
sm.removeAdditionalEffect()
sm.forcedFlip(True)
sm.setSpeakerType(3)
sm.setParam(37)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(JAY)
sm.playExclSoundWithDownBGM("Voice3.img/Kinesis/Etc/472.mp3", 100)
sm.sendNext("#face9#Now light 'em up with your attack skills.")
sm.playExclSoundWithDownBGM("Voice3.img/Kinesis/Etc/473.mp3", 100)
sm.sendSay("#face9#I'll switch your psy-limiter to #bTier 1#k.")
if sm.getChr().getJob() == 14000:
    sm.jobAdvance(FIRST_JOB)
    sm.giveAndEquip(PAWN_CHESS_PIECE)
sm.lockInGameUI(False, True)
sm.playExclSoundWithDownBGM("Voice3.img/Kinesis/Etc/474.mp3", 100)
sm.sendSay("#face9#If you press #gK#k to open the Skill window, you can see all your skills.\r\nUse them to defeat all the Training Robots.")
sm.playExclSoundWithDownBGM("Voice3.img/Kinesis/Etc/475.mp3", 100)
sm.sendSay("#face9#When you're done, meet me through the door on the left.")
sm.playSound("Sound/SoundEff.img/blackHeaven/metaldrop", 100)
sm.playSound("Sound/Field.img/flowervioleta/wink", 100)
sm.createQuestWithQRValue(22700, "V01=1;V02=1;kinetuto=1;kinetuto2=0;E1=1;E2=1")
sm.openUIWithOption(SKILL_WINDOW, PSYCHIC_FORCE)
sm.completeQuestNoRewards(22714)
sm.createQuestWithQRValue(22700, "V01=1;V02=1;kinetuto=1;kinetuto2=1;E1=1;E2=1")
sm.playSound("Party1/Clear", 100)
sm.showFieldEffect("monsterPark/clear", 0)
# Training Robot Cs for the attack skills (spawned by the official field script kinesisTuto1)
if not sm.hasMobsInField():
    for x in (-200, 100, 400, 700, 1000, 1250):
        sm.spawnMob(9300411, x, 63, False)
