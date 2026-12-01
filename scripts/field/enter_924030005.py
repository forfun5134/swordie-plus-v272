# Hidden Street: Stone Colossus (924030005), Kupo's ride for [Stone Colossus] Sudden Earthquake (31339).
# GMS 272.3 capture Stone-Colossus-03 (2026-11-24): the ride and the earthquake, then the quest starts and you're at
# Kupo's Station. One client effect at the end (direction event 28) isn't known and is left out.
KUPO = 2210002
SUDDEN_EARTHQUAKE = 31339
KUPOS_STATION = 240091000

if sm.hasQuest(SUDDEN_EARTHQUAKE) or sm.hasQuestCompleted(SUDDEN_EARTHQUAKE):
    sm.warp(KUPOS_STATION)
else:
    sm.lockInGameUI(True, False)
    sm.blind(1, 255, 0, 0, 0, 0)
    sm.zoomCamera(0, 1500, 0, 337, 242)
    sm.sendDelay(1000)
    sm.blind(0, 0, 0, 0, 0, 800)
    sm.sendDelay(3000)
    sm.setSpeakerType(3)
    sm.setColor(1)
    sm.setParam(37)
    sm.setInnerOverrideSpeakerTemplateID(KUPO)
    sm.sendNext("Now that we have some proper fuel, let's go even faster!")
    sm.sendSay("Wild hearts running wild on a wild path! \r\nThere's no better feeling in the world! ")
    sm.sendSay("Let's go go go!")
    sm.sendDelay(500)
    sm.zoomCamera(1500, 1000, 0, 337, 250)
    sm.sendDelay(2000)
    sm.blind(1, 255, 0, 0, 0, 800)
    sm.sendDelay(3000)
    sm.blind(0, 0, 0, 0, 0, 800)
    sm.sendDelay(2000)
    sm.sendNext("What's going on? An earthquake?")
    sm.sendSay("Oh no... the mountain is shaking to its summit!")
    sm.sendSay("I gotta stop here--it may be dangerous to go any further! ")
    sm.blind(1, 255, 0, 0, 0, 500)
    sm.sendDelay(500)
    sm.lockInGameUI(False, False)
    sm.startQuestNoCheck(SUDDEN_EARTHQUAKE)
    sm.warp(KUPOS_STATION)
sm.dispose()
