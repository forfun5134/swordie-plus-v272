# Hidden Mana Shrine (874000900): Ayame's ambush on an Oda mana shrine (65511 Ambush the Oda).
# GMS: a 15-minute room where the player defeats 50 Oda soldiers, then returns to Momijigaoka. The map holds no
# mobs of its own, so they come in waves of Fort Asura's own floor mobs (1F Oda Spearman, 2F Oda Mecha Infantry).
execfile("scripts/quest/_asura.py")

ODA_SPEARMAN = 9601547
ODA_MECHA_INFANTRY = 9601543
WAVES = 5
PER_WAVE = 10
GOAL_KILLS = WAVES * PER_WAVE
SHRINE_SECONDS = 15 * 60
# ground: y 357 from x -845 to 952
GROUND = 357
LEFT, RIGHT = -800, 900

if chr.getFieldID() != HIDDEN_MANA_SHRINE:
    sm.dispose()
sm.createClock(0, 0, SHRINE_SECONDS)
sm.warpFieldLaterIfStillIn(SHRINE_SECONDS * 1000, MOMIJIGAOKA)
sm.progressMessageFont(3, 20, 15, 0, "Defeat the Oda forces guarding the shrine.")
killed = 0
for wave in range(WAVES):
    for i in range(PER_WAVE):
        x = LEFT + (RIGHT - LEFT) * i // (PER_WAVE - 1)
        sm.spawnMob(ODA_SPEARMAN if i % 2 == 0 else ODA_MECHA_INFANTRY, x, GROUND, False)
    for i in range(PER_WAVE):
        sm.waitForMobDeath(ODA_SPEARMAN, ODA_MECHA_INFANTRY)
        killed += 1
        sm.progressMessageFont(3, 20, 15, 0, "Enemies Defeated: %d/%d" % (killed, GOAL_KILLS))

if sm.hasQuest(AMBUSH_THE_ODA):
    sm.completeQuest(AMBUSH_THE_ODA)
if sm.hasQuest(AYAMES_INVESTIGATION):
    sm.completeQuest(AYAMES_INVESTIGATION)
say(AYAME, "You've defeated the #rOda forces#k at the #rOda Hidden Mana Shrine#k! Good job.", True)
say(AYAME, "You've succeeded in disrupting the flow of mana to Fort Asura. At least for now.")
sm.warpInstanceOut(MOMIJIGAOKA)
sm.dispose()
