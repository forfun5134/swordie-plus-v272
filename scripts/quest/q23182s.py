# 23182 [Verne Mine] Wonny's Dilemma - start
execfile("scripts/quest/_verne_mine.py")

line(BAVAN, "#face0#Take it back. Eh? You want me to deliver it to #p2154004#? Eh, why bother? Not like she'll know whether I delivered it or not.", True)
if ask(BAVAN, "#face0#You know who would like useless junk like this? Watchman Wonny. You could try taking it to him."):
    if sm.canHold(GABRIELLES_CLOTHES, 1):
        sm.startQuest(parentID)
        sm.giveItem(GABRIELLES_CLOTHES)
    else:
        line(BAVAN, "#face0#I wanted to give you this stuff, but I can't right now... Could you clear some space in your inventory?", True)
sm.dispose()
