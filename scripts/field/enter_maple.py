# Maple Road : Maple Tree Hill (10000) - an Explorer or Dual Blade arrives from the book scene: the Start Quest guide points at Sugar (36301)
QUEST = 36301

if not sm.hasQuest(QUEST) and not sm.hasQuestCompleted(QUEST) and sm.getQuestEx(QUEST, "tuto") != "1":
    sm.setQuestEx(QUEST, "tuto", "1")
    sm.avatarOriented("UI/tutorial.img/34")
sm.dispose()
