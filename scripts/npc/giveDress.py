# Gabrielle's Suitcase (2159301): Albert's Daughter (23180) asks for Gabrielle's Clothes from the wardrobe
GABRIELLES_CLOTHES = 4037283
ALBERTS_DAUGHTER = 23180

if sm.hasQuest(ALBERTS_DAUGHTER) and not sm.hasItem(GABRIELLES_CLOTHES):
    sm.giveItem(GABRIELLES_CLOTHES)
    sm.setSpeakerID(2159301)
    sm.sendSayOkay("#b(You've grabbed Gabrielle's clothes. Deliver them to Albert.)#k")
sm.dispose()
