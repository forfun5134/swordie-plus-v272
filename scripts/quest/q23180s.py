# 23180 [Verne Mine] Albert's Daughter (Albert, Edelstein). Albert's old mansion (310000004) has no portal from town:
# the quest takes you there, and Gabrielle's Clothes (4037283) are in its closet. Handed in to Albert.
execfile("scripts/quest/_verne_mine.py")

CLOTHES = 4037283
MANSION = 310000004

accepted = sm.hasQuest(parentID)
if not accepted:
    line(ALBERT, "#face0#My name is #p2152006#. I used to be the Council President who led this town. Of course I'm nothing more than an old man now that the Black Wings have taken over...", True)
    line(ALBERT, "#face0#They rule because of my own ineptitude. I feel so terrible for the townspeople. But even this foolish old man has one thing he wishes for.")
    line(ALBERT, "#face0#That wish is to see the face of my poor daughter, #b#p2154004##k. When the Black Wings took control of the town, they seized Gabrielle and took her away as a hostage.")
    line(ALBERT, "#face0#They forced me to resign as Council President. I haven't seen her since that day. I'm told she's alive, but I can't imagine what she's going through!")
    line(ALBERT, "#face0#She's a hostage, so they'll keep her alive, but I doubt they're taking good care of her.")
    if ask(ALBERT, "#face0#Can you do me a favor? I want to deliver some items to #p2154004#."):
        sm.startQuest(parentID)
        line(ALBERT, "#face0#I assume the Black Wings are feeding her, since she's not dead, but she probably doesn't have anything decent to wear. My plan is to ask one of the Watchmen to deliver #t4032757# to her.", True)
        line(ALBERT, "#face0#Unfortunately, the mansion where #p2154004# and I once lived was taken by the #p2152007# long ago. I can't get near it.")
        line(ALBERT, "#face0#Can you go to the #b#m310000004##k and retrieve #b#t4032757##k from the wardrobe? I will reward you as much as I possibly can.")
        accepted = True
if accepted:
    if sm.sendAskYesNo("#b(Sneak into the #m310000004# now?)#k"):
        sm.warp(MANSION, 0)
        sm.setPlayerAsSpeaker()
        if not sm.hasItem(CLOTHES) and sm.canHold(CLOTHES, 1):
            sm.giveItem(CLOTHES)
        sm.sendSayOkay("#b(You've grabbed Gabrielle's clothes. Deliver them to Albert.)#k")
sm.dispose()
