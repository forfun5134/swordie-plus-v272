# Grand Athenaeum, Episode I story maps: remembers the map for the return and plays the hunting map sound
EPISODE_1_FIRST_MAP = 302000000
EPISODE_1_LAST_MAP = 302999999
EPISODE_1_RECORD = 32603
HUNTING_MAP_SOUND = "Sound/FarmSE.img/boxResult"
SOUND_VOLUME = 100

if EPISODE_1_FIRST_MAP <= sm.getFieldID() <= EPISODE_1_LAST_MAP:
    sm.setQuestEx(EPISODE_1_RECORD, "ep1", str(sm.getFieldID()))
    if sm.hasMobsInField():
        sm.playSound(HUNTING_MAP_SOUND, SOUND_VOLUME)
sm.dispose()
