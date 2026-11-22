# Shared by the trees of the Erimos General Store (410007505), npc_3006233 and npc_3006234. For 36707 Priest from
# Snowy Mountain 1, Bara's Migration Approval Document is hanging in them ("click on the trees", QuestInfo); the
# missing scripts left it there.
PRIEST_FROM_SNOWY_MOUNTAIN_1 = 36707
MIGRATION_APPROVAL_DOCUMENT = 4037087

if sm.hasQuest(PRIEST_FROM_SNOWY_MOUNTAIN_1) and not sm.hasItem(MIGRATION_APPROVAL_DOCUMENT):
    if sm.canHold(MIGRATION_APPROVAL_DOCUMENT, 1):
        sm.giveItem(MIGRATION_APPROVAL_DOCUMENT, 1)
        sm.chatScript("You found Bara's Migration Approval Document caught in the branches.")
    else:
        sm.chatScript("Make some room in your Etc inventory first.")
sm.dispose()
