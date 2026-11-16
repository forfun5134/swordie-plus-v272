# 2400315
import synchronize
from java.util.concurrent.locks import ReentrantLock

HOODLUMS_KILLED_KEY = "hoodlumKilled"
HOODLUMS_LOCK_KEY = "hoodlumLock"
HOODLUM_QUEST = 34601
LESSON_SKILL = 60021278
TOWN = 402000002
MAX_KILLS = 30


def kill_lock():
    if not field.hasProperty(HOODLUMS_LOCK_KEY):
        field.setProperty(HOODLUMS_LOCK_KEY, ReentrantLock())
    return field.getProperty(HOODLUMS_LOCK_KEY)


def count_kill():
    killed = field.getProperty(HOODLUMS_KILLED_KEY) if field.hasProperty(HOODLUMS_KILLED_KEY) else 0
    killed += 1
    field.setProperty(HOODLUMS_KILLED_KEY, killed)
    if sm.getChr() is None:
        return  # nobody left in the map to credit
    sm.progressMessageFont(1, 20, 4, 0, "Hoodlums taught a lesson: {}/{}".format(min(killed, MAX_KILLS), MAX_KILLS))
    if killed >= MAX_KILLS and field.getId() != TOWN:
        # the quest is handed in on its own record (clear=1)
        sm.setQRValue(HOODLUM_QUEST, "clear", "1")
        sm.completeQuest(HOODLUM_QUEST)
        sm.removeSkill(LESSON_SKILL)
        field.setProperty(HOODLUMS_KILLED_KEY, 0)
        sm.warp(TOWN)


# a death after everyone left has no field bound (a null binding leaves the name undefined)
if globals().get("field") is not None:
    # each death runs this script on its own thread: one at a time, so the last kill can't race the warp out
    lock = synchronize.apply_synchronized(field, kill_lock, ())
    lock.lock()
    try:
        count_kill()
    finally:
        lock.unlock()
