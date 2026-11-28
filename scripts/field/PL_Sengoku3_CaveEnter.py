# Hidden Mana Shrine (874000900): Ayame's ambush on an Oda mana shrine (65511 Ambush the Oda).
# GMS: a 15-minute room where the player defeats 50 Oda soldiers, then returns to Momijigaoka.
execfile("scripts/quest/_asura.py")

if chr.getFieldID() != HIDDEN_MANA_SHRINE:
    sm.dispose()
# ground: y 357 from x -845 to 952
oda_waves(357, -800, 900, MOMIJIGAOKA, "Defeat the Oda forces guarding the shrine.")

if sm.hasQuest(AMBUSH_THE_ODA):
    sm.completeQuest(AMBUSH_THE_ODA)
if sm.hasQuest(AYAMES_INVESTIGATION):
    sm.completeQuest(AYAMES_INVESTIGATION)
say(AYAME, "You've defeated the #rOda forces#k at the #rOda Hidden Mana Shrine#k! Good job.", True)
say(AYAME, "You've succeeded in disrupting the flow of mana to Fort Asura. At least for now.")
sm.warpInstanceOut(MOMIJIGAOKA)
sm.dispose()
