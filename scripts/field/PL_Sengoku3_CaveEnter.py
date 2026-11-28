# Hidden Mana Shrine (874000900): Ayame's ambush on an Oda mana shrine (65511 Ambush the Oda), and the shrines that
# 65514 Hidden Mana Shrines' random portals open (house rule, AsuraManaShrines).
# GMS: a 15-minute room where the player defeats 50 Oda soldiers, then returns to Momijigaoka.
from net.swordie.ms.client.character.quest import AsuraManaShrines

execfile("scripts/quest/_asura.py")

if chr.getFieldID() != HIDDEN_MANA_SHRINE:
    sm.dispose()

story = sm.hasQuest(AMBUSH_THE_ODA) or sm.hasQuest(AYAMES_INVESTIGATION)
back_to = MOMIJIGAOKA
if not story and sm.hasQuest(AsuraManaShrines.QUEST):
    # a shrine from a random portal goes back where it was entered, cleared or timed out
    came_from = AsuraManaShrines.entryMap(chr)
    if came_from > 0:
        back_to = came_from

# ground: y 357 from x -845 to 952
oda_waves(357, -650, 750, back_to, "Defeat the Oda forces guarding the shrine.")  # in from the edges, on screen

if sm.hasQuest(AMBUSH_THE_ODA):
    sm.completeQuest(AMBUSH_THE_ODA)
if sm.hasQuest(AYAMES_INVESTIGATION):
    sm.completeQuest(AYAMES_INVESTIGATION)
if not story and sm.hasQuest(AsuraManaShrines.QUEST):
    AsuraManaShrines.recordClear(chr)  # one more for today; the third hands the daily in
say(AYAME, "You've defeated the #rOda forces#k at the #rOda Hidden Mana Shrine#k! Good job.", True)
say(AYAME, "You've succeeded in disrupting the flow of mana to Fort Asura. At least for now.")
sm.warpInstanceOut(back_to)
sm.dispose()
