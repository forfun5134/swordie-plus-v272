# Tree (3006234, Npc.wz script npc_3006234), Erimos General Store (410007505) - Priest from Snowy Mountain 1 (36707, Khali). Bara's Migration
# Approval Document (4037087) is "hanging somewhere in the trees" there, found by clicking on them (QuestInfo). The
# store has four trees with one id (3006233) and this one with its own (Map.wz life): this is the tree that has it.
# Nothing else gives the document. The trees have no lines in the client data.
DOCUMENT = 4037087
if sm.hasQuest(36707) and not sm.hasItem(DOCUMENT) and sm.canHold(DOCUMENT):
    sm.giveItem(DOCUMENT)
sm.dispose()
