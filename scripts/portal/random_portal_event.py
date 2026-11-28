# A random portal of type Event. House rule: AsuraManaShrines opens these for 65514 [The Asura Crisis] Hidden Mana
# Shrines, a portal to one of Oda's Hidden Mana Shrines (874000900, PL_Sengoku3_CaveEnter). Nothing else opens them.
from net.swordie.ms.client.character.quest import AsuraManaShrines

execfile("scripts/quest/_asura.py")

field = chr.getField()
if sm.hasQuest(AsuraManaShrines.QUEST):
    say(AYAME, "This is one of the #rOda's Hidden Mana Shrines#k! Go in and stop them from sending its mana to "
        "#rFort Asura#k.", True)
    field.removeLife(objectID, False)
    AsuraManaShrines.rememberEntry(chr)
    sm.warpInstanceIn(HIDDEN_MANA_SHRINE, 0)
else:
    field.removeLife(objectID, False)
sm.dispose()
