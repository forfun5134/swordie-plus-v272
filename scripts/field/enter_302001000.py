# Grand Athenaeum : Grand Athenaeum (302001000)
FOOD_FOR_THE_SOUL = 32666
INTRO_RECORD = 502512
INTRO = 302002000

if sm.getQuestEx(INTRO_RECORD, "Dir") != "1":
    sm.lockInGameUI(True, False)
    sm.createQuestWithQRValue(FOOD_FOR_THE_SOUL, "clear=0")
    sm.lockInGameUI(False, True)
    sm.warp(INTRO)
    sm.dispose()
quest = chr.getQuestManager().getQuestById(FOOD_FOR_THE_SOUL)
if quest is not None:
    cleared = 0
    for key, value in quest.getProperties().items():
        if key.startswith("ch") and value == "1":
            cleared += 1
    if cleared > 0 and sm.getQuestEx(FOOD_FOR_THE_SOUL, "clear") != str(cleared):
        sm.setQuestEx(FOOD_FOR_THE_SOUL, "clear", str(cleared))
sm.dispose()
