# Empress' Road : Crossroads of Ereve (130000200) - the world map guide for a Cygnus Knight who is about to look for Baroq
PREVIOUS_QUEST = 36461
SEARCH_QUEST = 36462

if sm.hasQuestCompleted(PREVIOUS_QUEST) and not sm.hasHadQuest(SEARCH_QUEST):
    sm.avatarOriented("UI/tutorial.img/202504UI/worldMap")
sm.dispose()
