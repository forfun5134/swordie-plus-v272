OBELISK_QUEST = 1572

if sm.hasQuest(OBELISK_QUEST):
    sm.systemMessage("You can't enter the Obelisk just yet.")
    sm.setQuestEx(OBELISK_QUEST, "quest", "1")
sm.dispose()
