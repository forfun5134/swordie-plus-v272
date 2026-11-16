# Guild Castle : Duke Dylan Castle Lobby - the stairs to the office: the scene or the office the questline is at
execfile("scripts/portal/_guild_castle_door.py")
FIRST_QUEST = QUEST
FIND_ENERGY_STONE = 66653
BLAZING_BRILLIANCE = 66654
DOORS_TRIED = 2
OPENING_SCENE = 870001005
ENERGY_STONE_OFFICE = 870001001
GRADER_OFFICE = 870001002
OFFICE_PORTAL = 2

dest = 0
tried = sm.getQuestEx(STORY, "door")
if sm.hasQuest(FIRST_QUEST):
    if tried.isdigit() and int(tried) >= DOORS_TRIED:
        dest = OPENING_SCENE
elif sm.hasQuestCompleted(BLAZING_BRILLIANCE):
    dest = ENERGY_STONE_OFFICE
elif sm.hasQuestCompleted(FIND_ENERGY_STONE):
    dest = GRADER_OFFICE
elif sm.hasQuestCompleted(FIRST_QUEST):
    dest = ENERGY_STONE_OFFICE
if dest == 0:
    lockedDoor()
else:
    sm.playSound("Sound/PL_Sound.img/GuildCastle/direction/opend", 100)
    sm.warp(dest, OFFICE_PORTAL)
sm.dispose()
