# Hidden Street: Stone Colossus (924030002), Chino's elevator for [Stone Colossus] Wanderin' the Colossus (31342).
# GMS 272.3 capture Stone-Colossus-03 (2026-11-24): the ride up, then the quest starts, record 31357 "on", and you're
# at the Top of Chino's Station. One client effect at the end (direction event 28) isn't known and is left out.
CHINO_SCENE = 2210013
WANDERIN = 31342
TOP_OF_CHINOS_STATION = 240092000

if sm.hasQuest(WANDERIN) or sm.hasQuestCompleted(WANDERIN):
    sm.warp(TOP_OF_CHINOS_STATION)
else:
    sm.lockInGameUI(True, False)
    sm.blind(1, 255, 0, 0, 0, 0)
    sm.zoomCamera(0, 1500, 0, 170, 100)
    sm.sendDelay(1000)
    sm.blind(0, 0, 0, 0, 0, 800)
    sm.sendDelay(3000)
    sm.setSpeakerType(3)
    sm.setColor(1)
    sm.setParam(37)
    sm.setInnerOverrideSpeakerTemplateID(CHINO_SCENE)
    sm.sendNext("Remember to pop your ears as we ascend! And stay calm! The air at that altitude can make the mind go... "
                "funny.")
    sm.sendSay("Whew. Normally we'd be swarmed by those blasted bees, but things are nice and calm now that you cleared them "
               "out.")
    sm.sendSay("Hard does pay... sometimes.")
    sm.sendDelay(500)
    sm.sendNext("You're not scared of heights, are you? Well, hold on tight! ")
    sm.sendSay("Time to go up!")
    sm.blind(1, 255, 0, 0, 0, 500)
    sm.sendDelay(500)
    sm.lockInGameUI(False, False)
    sm.startQuestNoCheck(WANDERIN)
    sm.setQRValue(31357, "on", False)
    sm.warp(TOP_OF_CHINOS_STATION)
sm.dispose()
