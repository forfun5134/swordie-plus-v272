# Old Return To Town Scroll | (Part of the Root Abyss Quest Line)
QUEST = 30004
ROOT_ABYSS_QUEST_SLEEPYWOOD = 910700000
SLEEPYWOOD = 105000000

sm.consumeItem(parentID)
if sm.hasQuest(QUEST):
    sm.setQuestEx(QUEST, "oldscroll", "2")
    sm.warp(ROOT_ABYSS_QUEST_SLEEPYWOOD)
else:
    sm.warp(SLEEPYWOOD, 0)
