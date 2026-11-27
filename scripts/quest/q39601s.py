# id 39601 (Reclaiming a Memory): Adele's memory quest, self-started at Lv 10 after First Sword's Calling (39651).
# Quest.wz has no Say data: the line is the quest's own start text (inferred). j counts the Sword's Calling quests done
# (of 5) and q the Hidden Memory quests done (of 9), the keys its quest log and completion read; as on GMS they already
# count the ones finished before it starts.
execfile("scripts/quest/_adele_tutorial.py")

SWORD_CALLINGS = (39651, 39652, 39653, 39654, 39657)
HIDDEN_MEMORIES = (39661, 39662, 39663, 39664, 39665, 39666, 39667, 39668, 39670)


def done(quests):
    return str(sum(1 for q in quests if sm.hasQuestCompleted(q)))


if not sm.hasQuest(parentID) and not sm.hasQuestCompleted(parentID):
    me("#b(You must recover your suppressed memory somehow.)#k")
    sm.startQuest(parentID)
    sm.setQuestEx(parentID, {"j": done(SWORD_CALLINGS), "q": done(HIDDEN_MEMORIES)})
sm.dispose()
