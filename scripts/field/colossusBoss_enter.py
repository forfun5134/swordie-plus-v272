# Stone Colossus Heart (240093300 / the [Stone Colossus] Colossal Clean Up 7 copy 240093310), Map.wz onUserEnter.
# GMS 272.3 capture Stone-Colossus-04 (2026-11-24), the quest copy: record 31358 "on", Valerie's lines, the fight;
# when Tarantulus falls, the clear effect and sound, and two seconds later the Battle-Scarred Heart of the Colossus
# (924030008), where Guwaru's scene plays. Not done here: GMS also shows Valerie and Guwaru in the scene (local NPCs
# with "summon"), and a few client effects (field effect 0x23, direction events 7 and 28) whose meaning isn't known.
# The repeat copy (240093300) isn't captured: nothing happens there.
VALERIE = 2210015
TARANTULUS = 8800400
CLEAN_UP_7 = 31351
BATTLE_SCARRED_HEART = 924030008

if sm.getFieldID() == 240093310 and sm.hasQuest(CLEAN_UP_7) and sm.getQRValue(CLEAN_UP_7, "boss") != "1":
    sm.setQRValue(31358, "on", False)
    sm.lockInGameUI(True, False)
    sm.blind(1, 255, 0, 0, 0, 0)
    sm.zoomCamera(0, 1000, 0, 50, 50)
    sm.forcedFlip(False)
    sm.sendDelay(1000)
    sm.blind(0, 0, 0, 0, 0, 800)
    sm.sendDelay(1000)
    sm.setSpeakerType(3)
    sm.setColor(1)
    sm.setParam(37)
    sm.setInnerOverrideSpeakerTemplateID(VALERIE)
    sm.sendNext("That must be Colossus's heart! It's under attack!")
    sm.sendSay("Someone is protecting the heart, but don't think they can last much longer!")
    sm.setParam(57)
    sm.sendSay("Is that...")
    sm.sendSay("Let's take out these monsters first--we can ask questions later!")
    sm.lockInGameUI(False, False)
    sm.waitForMobDeath(TARANTULUS)
    sm.showFieldEffect("monsterPark/clear")
    sm.playSound("Party1/Clear")
    sm.invokeAfterDelay(2000, "warp", BATTLE_SCARRED_HEART, 0, False)
sm.dispose()
