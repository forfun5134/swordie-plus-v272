# Onyx Dragon Egg (2144007) | Leafre of Past: the egg Afrien asked for (The Last Onyx Dragon)
execfile("scripts/quest/_silent_crusade.py")

LAST_ONYX_DRAGON = 31173
LAST_ONYX_DRAGON_EGG = 4033081

if sm.hasQuest(LAST_ONYX_DRAGON) and not sm.hasItem(LAST_ONYX_DRAGON_EGG) and sm.canHold(LAST_ONYX_DRAGON_EGG):
    sm.giveItem(LAST_ONYX_DRAGON_EGG)
    sm.createQuestWithQRValue(EGG_FOUND, "1")
    sayAs(2144007, AFRIEN, "The egg is safe. Please, take good care of it.")
sm.dispose()
