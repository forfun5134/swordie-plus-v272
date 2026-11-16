# Dark Sea : Temple of the Radiant Star (993218080)
import time

FALSE_REALITY = 36546
MALEFIC_SPIRIT = 8645437
DEFEAT_GOAL = 50
FIGHT_SECONDS = 300
POPUP_MS = 1500
FINISH_DELAY = 2.5
SILENT_VALLEY = 993218069

if sm.hasQuestCompleted(FALSE_REALITY):
    sm.dispose()
sm.addPopUpSay(0, POPUP_MS, "#face0#I'm trapped...in an illusion...!", "")
sm.addPopUpSay(0, POPUP_MS, "#face0#There's no time...I have to fight her servants to escape!", "")
sm.createClock(0, 0, FIGHT_SECONDS)
for killed in range(1, DEFEAT_GOAL + 1):
    sm.waitForMobDeath(MALEFIC_SPIRIT)
    sm.chatScript("Enemies Defeated: %d/%d" % (killed, DEFEAT_GOAL))
time.sleep(FINISH_DELAY)
sm.warpInstanceOut(SILENT_VALLEY, 0)
sm.dispose()
