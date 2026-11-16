execfile("scripts/quest/_lethe_story.py")
import time

SENTINEL = 8645492
FIRE_SENTINEL = 8645493
EXPLORER_SPIRIT = 8645494
LION_1 = 8645495
LION_2 = 8645496
BERSERK_ORANGE_MUSHROOM = 8645490
MUSHMOM = 8645491

FIGHT_SECONDS = 1200
BOSS_DOWN_PAUSE_SECONDS = 2.5
STORY_FIGHT_PAUSE_SECONDS = 2
TOWER = 993299750
FIRST_FLOOR_LINE = "#face0#There are yet monsters that I should dispatch."
FIRST_FLOOR_LINE_MS = 1500

TOWER_SPOTS = ((-100, -1425), (0, -1425), (100, -1425), (200, -1425), (200, -1210), (100, -1210), (0, -1210),
               (-100, -987), (0, -987), (100, -987), (200, -987), (0, -730), (100, -730),
               (-280, -631), (-27, -358), (-235, -28), (190, -354), (-38, -28), (190, -28), (-193, -28))
S, F = SENTINEL, FIRE_SENTINEL
FLOORS = {
    993299750: (S,) * 20,
    993299760: (S, S, F, S, F, S, F, S, F, F, S, F, S, F, F, S, F, S, F, S),
    993299770: (F,) * 20,
}
FIGHTS = {
    993299780: (37227, ((EXPLORER_SPIRIT, 150, 1),), 993299709),
    993299790: (37231, ((LION_1, 535, 422), (LION_2, 335, 422)), 993299711),
}
STORY_FIGHTS = {
    993299730: ((BERSERK_ORANGE_MUSHROOM, 30), 993299703),
    993299740: ((MUSHMOM, 1), 100000201),
}
MUSHMOM_SPOT = (-886, 215)
MUSHROOM_TRAIL = 993299730
MUSHROOM_TRAIL_LINES = (
    (2500, "#face0#To #bBeckon: Fel#k, I need but cast a spell."),
    (4500, "#face0#And then to keep my vassal on the field, I need only to #bSurfeit#k her with might."),
)


def count_kills(ids, total):
    for killed in range(1, total + 1):
        sm.waitForMobDeath(*ids)
        sm.chatScript("Enemies Defeated: %d/%d" % (killed, total))


field = chr.getField()
fid = field.getId()
floor = FLOORS.get(fid)
if floor is not None:
    if fid == TOWER:
        sm.setInstanceTime(FIGHT_SECONDS)
        sm.addPopUpSay(LETHE, FIRST_FLOOR_LINE_MS, FIRST_FLOOR_LINE, "")
    for mob, (x, y) in zip(floor, TOWER_SPOTS):
        sm.spawnMob(mob, x, y)
    count_kills(sorted(set(floor)), len(floor))
elif fid in STORY_FIGHTS:
    (mob, count), after = STORY_FIGHTS[fid]
    sm.setInstanceTime(FIGHT_SECONDS)
    if fid == MUSHROOM_TRAIL:
        for ms, text in MUSHROOM_TRAIL_LINES:
            sm.addPopUpSay(LETHE, ms, text, "")
    else:
        sm.spawnMob(mob, MUSHMOM_SPOT[0], MUSHMOM_SPOT[1])
    count_kills((mob,), count)
    if mob == MUSHMOM:
        sm.startQuest(37224)
        sm.setQuestEx(37224, "dummy", "1")
    else:
        sm.setQuestEx(37216, "mp", "end")
    time.sleep(STORY_FIGHT_PAUSE_SECONDS)
    sm.warpInstanceOut(after, 0)
elif fid in FIGHTS:
    quest, mobs, after = FIGHTS[fid]
    sm.setInstanceTime(FIGHT_SECONDS)
    for mob, x, y in mobs:
        sm.spawnMob(mob, x, y)
    count_kills([mob for mob, x, y in mobs], len(mobs))
    sm.setQuestEx(quest, "boss", "end")
    time.sleep(BOSS_DOWN_PAUSE_SECONDS)
    sm.warpInstanceOut(after, 0)
sm.dispose()
