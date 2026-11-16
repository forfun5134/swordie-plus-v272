# Moonlight Bamboo Grove : The Crow's Test (800026100)
import time

CROWS_TEST = 800026100
TENGU_NPC = 9113002
TENGU_INTRO = 9400084
TENGU_BOSS = 9400080
TENGU_NPC_X = 580
TENGU_NPC_Y = -45
START = "start"
TENGU_S_TRAINING = 58790
TRIAL_REWARDS = 58791
TRIAL_SECONDS = 3000
DEATH_COUNT = 10
INTRO_SECONDS = 2.1
BOSS_DELAY_SECONDS = 2.5
CLEAR_EXP = 1056000
REWARD_ROOM = 800026001

if sm.getFieldID() != CROWS_TEST:
    sm.dispose()
sm.setInstanceTime(TRIAL_SECONDS, REWARD_ROOM)
sm.setDeathCount2(DEATH_COUNT)
sm.spawnNpc(TENGU_NPC, TENGU_NPC_X, TENGU_NPC_Y)
while not sm.fieldHasProperty(START):
    time.sleep(0.5)
    if sm.getFieldID() != CROWS_TEST:
        sm.dispose()
sm.removeNpc(TENGU_NPC)
sm.spawnMob(TENGU_INTRO, TENGU_NPC_X, TENGU_NPC_Y)
time.sleep(INTRO_SECONDS)
sm.removeMobByTemplateId(TENGU_INTRO)
time.sleep(BOSS_DELAY_SECONDS)
sm.setQuestEx(TENGU_S_TRAINING, "EnterCount", str(int(sm.getQuestEx(TENGU_S_TRAINING, "EnterCount") or 0) + 1))
pos = chr.getField().getRandomPosOnWalkableFoothold(30, False)
sm.spawnMob(TENGU_BOSS, pos.getX(), pos.getY())
sm.waitForMobDeath(TENGU_BOSS)
sm.showFieldEffect("monsterPark/clear", 0)
sm.playSound("Party1/Clear", 100)
sm.setQuestEx(TRIAL_REWARDS, "ClearCount", str(int(sm.getQuestEx(TRIAL_REWARDS, "ClearCount") or 0) + 1))
sm.setQuestEx(TENGU_S_TRAINING, "killCount", str(int(sm.getQuestEx(TENGU_S_TRAINING, "killCount") or 0) + 1))
sm.setQuestEx(TRIAL_REWARDS, "RewardCount", "1")
sm.giveExp(CLEAR_EXP)
sm.warpInstanceOut(REWARD_ROOM, 0)
sm.dispose()
