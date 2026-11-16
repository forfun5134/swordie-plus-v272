# Heliseum Reclamation HQ : Reclamation HQ Surroundings 1 and 2 (Trouble at HQ, 38810): two timed hunts against the Specters
import time

HQ_SURROUNDINGS_1 = 993167510
HQ_SURROUNDINGS_2 = 993167520
COMMANDER_BARRACKS = 401000001
TROUBLE_AT_HQ = 38810
BATTLE_KEY = "battle"
SPECTER_BATTLE_HOUND = 2400120
SPECTER_TAMER = 2400121
STAGE_SECONDS = 1200
CLOCK_PROPERTY = "clockSeconds"
STAGE_BANNER = "aswan/stageEff/stage"
STAGE_NUMBER = "aswan/stageEff/number/1"
FINAL_BANNER = "aswan/stageEff/final"
CLEAR_EFFECT = "monsterPark/clear"
CLEAR_SOUND = "Party1/Clear"
SOUND_VOLUME = 100
POPUP_MS = 3000
NEXT_STAGE_DELAY = 2
LAST_STAGE_DELAY = 4
DEFEATED = "Enemies Defeated: %d/%d"
STAGES = {
    HQ_SURROUNDINGS_1: (17, "You must eliminate all monsters before moving on.", 3001000, "Are you...? Are you the reinforcements Beldar spoke of? Please, take out those Specters!"),
    HQ_SURROUNDINGS_2: (18, "Please eliminate all the monsters first.", 3001001, "Are you the reinforcements? Nevermind, there's no time to talk! Take out the Specters!"),
}

field = chr.getField()
field_id = sm.getFieldID()
if field_id not in STAGES:
    sm.dispose()
total, notice, popup_npc, popup_text = STAGES[field_id]
seconds = STAGE_SECONDS
instance = chr.getInstance()
if instance is not None and sm.hasInstanceProperty(CLOCK_PROPERTY):
    seconds = int(instance.getProperty(CLOCK_PROPERTY))
started = time.time()
sm.createClock(0, 0, seconds)
sm.warpFieldLaterIfStillIn(seconds * 1000, field.getInfo().getForcedReturn())
if field_id == HQ_SURROUNDINGS_1:
    sm.showFieldEffect(STAGE_BANNER, 0)
    sm.showFieldEffect(STAGE_NUMBER, 0)
else:
    sm.showFieldEffect(FINAL_BANNER, 0)
sm.chatScript(notice)
sm.addPopUpSay(popup_npc, POPUP_MS, popup_text, "")
for killed in range(1, total + 1):
    sm.waitForMobDeath(SPECTER_BATTLE_HOUND, SPECTER_TAMER)
    sm.chatScript(DEFEATED % (killed, total))
sm.showFieldEffect(CLEAR_EFFECT, 0)
sm.playSound(CLEAR_SOUND, SOUND_VOLUME)
if field_id == HQ_SURROUNDINGS_1:
    time.sleep(NEXT_STAGE_DELAY)
    sm.setNextInstanceProperty(CLOCK_PROPERTY, seconds - int(time.time() - started))
    sm.warpInstanceIn(HQ_SURROUNDINGS_2, 0)
else:
    sm.setQuestEx(TROUBLE_AT_HQ, BATTLE_KEY, "1")
    time.sleep(LAST_STAGE_DELAY)
    sm.warpInstanceOut(COMMANDER_BARRACKS, 0)
sm.dispose()
