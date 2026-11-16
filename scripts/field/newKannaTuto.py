# Kanna's start (807100110): the Play or Skip screen, then the story from Hinomaru.
MAPLE_ADMINISTRATOR = 2007
FIRST_STORY_FIELD = 874010000
MOMIJIGAOKA = 807000000
TARGET_LEVEL = 10
FIRST_JOB = 4200
FIRST_QUEST = 68520
LAST_SKIPPED_QUEST = 68536
EXTRA_SKIPPED_QUESTS = (68545, 68546, 68547)
STARTER_POTION = 2000059
OUTFIT = (1003570, 1052479, 1082450, 1072684, 1254001, 1354300, 1142506)
YIN_AND_YANG_QUEST = 61123

sm.setSpeakerID(MAPLE_ADMINISTRATOR)
sm.removeEscapeButton()
sm.lockInGameUI(True, False)
sm.blind(True, 255, 0, 0, 0, 0)
if sm.askTutorialSkip(MOMIJIGAOKA):
    if sm.getChr().getLevel() < TARGET_LEVEL:
        sm.addLevel(TARGET_LEVEL - sm.getChr().getLevel())
    sm.jobAdvance(FIRST_JOB)
    for quest in list(range(FIRST_QUEST, LAST_SKIPPED_QUEST + 1)) + list(EXTRA_SKIPPED_QUESTS):
        if not sm.hasQuestCompleted(quest):
            sm.completeQuestNoRewards(quest)
    if not sm.hasItem(STARTER_POTION):
        sm.giveItem(STARTER_POTION, 100)
    for item in OUTFIT:
        sm.giveAndEquip(item)
    sm.completeQuestNoRewards(YIN_AND_YANG_QUEST)
    sm.blind(False, 0, 0, 0, 0, 0)
    sm.lockInGameUI(False)
    sm.warp(MOMIJIGAOKA)
    sm.dispose()
sm.lockInGameUI(False, True)
sm.warp(FIRST_STORY_FIELD)
sm.dispose()
