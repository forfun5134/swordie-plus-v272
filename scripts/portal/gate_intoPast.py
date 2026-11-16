# Three Doors (270000000), door to the past: straight to Past of the Verdure once Path to the Past is complete

PATH_TO_THE_PAST = 3500
PAST_OF_THE_VERDURE = 270010000

if sm.hasQuestCompleted(PATH_TO_THE_PAST):
    sm.warp(PAST_OF_THE_VERDURE, 0)
else:
    sm.chat("You do not have the Goddess' permission to enter through the Door to the Past.")
sm.dispose()
