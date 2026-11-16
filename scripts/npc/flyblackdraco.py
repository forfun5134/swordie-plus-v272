# Tamil (2144009) | Leafre of Past: the dragon flight to the Temple of Time, once To the Temple of Time is done
execfile("scripts/quest/_silent_crusade.py")

TO_THE_TEMPLE_OF_TIME = 31177
TEMPLE_OF_TIME_ENTRANCE = 200090520
BLACK_FLYING_DRACO = 2210070

if sm.hasQuestCompleted(TO_THE_TEMPLE_OF_TIME):
    npcSpeaker(TAMIL, 0)
    answer = sm.sendSay("Well, I promised. If you really choose, I will transform you into a #rDragon#k. It's your choice.\r\n\r\n#L0##bTransform me into a Dragon!#k#l")
    if answer == 0:
        sm.warpInstanceIn(TEMPLE_OF_TIME_ENTRANCE)
        sm.useItem(BLACK_FLYING_DRACO)
sm.dispose()
