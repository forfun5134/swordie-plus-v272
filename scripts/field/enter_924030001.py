# Hidden Street: Stone Colossus (924030001), Kupo's test drive for [Stone Colossus] Rolling with Kupo (31336).
# GMS 272.3 capture Stone-Colossus-02 (2026-11-24): the scene, then the quest starts and you're back at the Explorer
# Base. One client effect at the end (direction event 28) isn't known and is left out.
KUPO = 2210002
ROLLING_WITH_KUPO = 31336
EXPLORER_BASE = 240090000

if sm.hasQuest(ROLLING_WITH_KUPO) or sm.hasQuestCompleted(ROLLING_WITH_KUPO):
    sm.warp(EXPLORER_BASE)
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
    sm.sendNext("This is the path to the Stone Colossus!")
    sm.zoomCamera(0, 1500, 1000, 400, 25)
    sm.sendNext("See the Stone Colossus looming in the distance?\r\nIt'll take some time to get all the way there! \r\n"
                "Especially with all these obstacles!")
    sm.sendDelay(1500)
    sm.zoomCamera(0, 1500, 1000, 337, 242)
    sm.sendNext("Wait, #ryour pal is looking a little green around the gills#k.")
    sm.sendSay("Uh... Please don't get sick while we're moving.")
    sm.sendSay("We're not that far out, so let's head back to the #bExplorer Base#k.")
    sm.blind(1, 255, 0, 0, 0, 500)
    sm.sendDelay(500)
    sm.lockInGameUI(False, False)
    sm.startQuestNoCheck(ROLLING_WITH_KUPO)
    sm.warp(EXPLORER_BASE)
sm.dispose()
