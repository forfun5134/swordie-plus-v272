# Handsome Monk's Temple : Temple Entrance (410000230)
TUTORIAL_TARGET = 1951
PRESSED_PLUM_BLOSSOMS = 36840

sm.reservedEffectRepeat("Map/Obj/guide.img/tutorial/key/8", True, False, 1130, -90, 1)
if sm.hasQuest(PRESSED_PLUM_BLOSSOMS) and sm.getQuestEx(TUTORIAL_TARGET, "questID") != str(PRESSED_PLUM_BLOSSOMS):
    sm.setQuestEx(TUTORIAL_TARGET, "targetMapID", "410000230")
    sm.setQuestEx(TUTORIAL_TARGET, "questID", str(PRESSED_PLUM_BLOSSOMS))
sm.dispose()
