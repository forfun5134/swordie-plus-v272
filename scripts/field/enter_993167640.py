# 993167640 Tyrant's Castle 1st Floor: Tiron's report at the start of [Heliseum] Counterattack (38856), then the
# floor's Warrior Specters.
execfile("scripts/quest/_heliseum_nova.py")
execfile("scripts/field/_tyrant_castle_floor.py")

TIRON = 3001142
EDEA_SCENE = 3001125

if sm.hasQuest(38856) and not sm.isComplete(38856):
    scene(TIRON, BOX, "#face0#Edea! It's just like we thought! The enemies are marching toward the black market!")
    scene(EDEA_SCENE, BOX, "#face0#Great. Let's get into position and catch them off guard.")
    scene(EDEA_SCENE, BOX, "#face0#Frankly, if you marched with our army, they'd just be in your way. You're better served going your own way. Good luck out there.")
if counterattackFloor():
    runCounterattackFloor(sm.getFieldID())
sm.dispose()
