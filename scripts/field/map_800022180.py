# Grieving Grotto : Resting Place (800022180)
THE_PLIGHT_OF_THE_PALE_SPECTER = 58744
PALE_SPECTER = 9112009
BOX = 37
THE_GOSPEL_OF_NUE = 4034858
RESTING_PLACE = 800022004
PALE_SPECTER_FIGHT = 9400036
FIGHT_SECONDS = 300
AFTER_KILL_DELAY = 10800

if sm.getChr() is None:
    sm.dispose()  # nobody in the map; the else branch is the scene
else:
    sm.lockInGameUI(True, False)
    pale_specter = sm.sendNpcController(PALE_SPECTER, 200, -154)
    sm.showNpcSpecialActionByObjectId(pale_specter, "summon", 0)
    sm.blind(True, 255, 0, 0, 0, 0)
    sm.sendDelay(1200)
    sm.blind(False, 0, 0, 0, 0, 1000)
    sm.sendDelay(1400)
    sm.setSpeakerType(3)
    sm.setParam(BOX)
    sm.setColor(1)
    sm.setInnerOverrideSpeakerTemplateID(PALE_SPECTER)
    sm.sendNext("Wow! This is the Unholy Water! Thank you, I'll reward you for this!")
    sm.sendDelay(1500)
    sm.sendNext("Mmm! It even tastes great!")
    sm.sendSay("Ugh... I think something's wrong...")
    sm.sendDelay(1500)
    sm.showEffect("Effect/OnUserEff.img/emotionBalloon/exclamation3", 0, 0, 0, 0, pale_specter, True, 0)
    sm.sendNext("Ooh, It tickles! So... much power! AHAHAHA!")
    sm.sendNpcController(pale_specter, False)
    sm.lockInGameUI(False, True)
    sm.giveItem(THE_GOSPEL_OF_NUE, 1)
    sm.createClock(0, 0, FIGHT_SECONDS)
    pos = field.getRandomPosOnWalkableFoothold(30, False)
    sm.spawnMob(PALE_SPECTER_FIGHT, pos.getX(), pos.getY())
    sm.waitForMobDeath(PALE_SPECTER_FIGHT)
    sm.sendDelay(AFTER_KILL_DELAY)
    sm.warpInstanceOut(RESTING_PLACE, 0)
    sm.dispose()
