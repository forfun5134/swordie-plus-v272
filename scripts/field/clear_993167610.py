# 993167610 Path to City Center, its Specters beaten: [Heliseum] Edea's Magical Surprise (38832)
SURPRISE_QUEST = 38832
CLEAR_EFFECT = "monsterPark/clear"
CLEAR_SOUND = "Party1/Clear"
SOUND_VOLUME = 100

sm.showFieldEffect(CLEAR_EFFECT, 0)
sm.playSound(CLEAR_SOUND, SOUND_VOLUME)
if sm.hasQuest(SURPRISE_QUEST):
    sm.setQuestEx(SURPRISE_QUEST, "battle", "1")
sm.dispose()
