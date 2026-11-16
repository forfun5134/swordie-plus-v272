# The Memory Keeper's memory of the birth of Arcane River (quest 1466): how the scene ends, shared by its three maps
A_GREATER_POWER = 1466
QUEST_ALERT = 1099
THREE_DOORS = 270000000
GATE_OF_THE_PRESENT_PORTAL = 7


def finishMemory():
    sm.setStandAloneMode(False)
    sm.hideUser(False)
    sm.setQuestEx(QUEST_ALERT, "qid", str(A_GREATER_POWER))
    sm.startQuest(A_GREATER_POWER)
    sm.setQuestEx(A_GREATER_POWER, "dir", "end")
    sm.lockInGameUI(False, False)
    sm.warp(THREE_DOORS, GATE_OF_THE_PRESENT_PORTAL)


def memorySeen():
    return sm.hasQuest(A_GREATER_POWER) or sm.hasQuestCompleted(A_GREATER_POWER)
