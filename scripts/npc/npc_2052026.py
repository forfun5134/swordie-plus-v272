# Intergalactic Transmitter, Boswell Field IV. The Mothership entrance completes the story objective.
TRANSMITTER_QUEST = 3481
CORRIDOR_102 = 221030520

if not sm.hasQuest(TRANSMITTER_QUEST) and not sm.hasQuestCompleted(TRANSMITTER_QUEST):
    sm.startQuestIfAble(TRANSMITTER_QUEST)

if sm.hasQuest(TRANSMITTER_QUEST):
    sm.setQRValue(TRANSMITTER_QUEST, "1", "enter")
    if sm.completeQuest(TRANSMITTER_QUEST):
        sm.warp(CORRIDOR_102, 3)
else:
    sm.warp(CORRIDOR_102, 3)
