# 1402 Magicians of Ellinia - Grendel the Really Old, the 1st job advancement to Magician
from net.swordie.ms.client.character import AutoAbilityModule
GRENDEL = 1032001
MAGICIAN = 200
BEGINNER_WAND = 1372043
BEGINNER_MEDAL = 1142107
BASE_STAT = 4
MAIN_STAT = 20
AP_PER_LEVEL = 5

sm.setSpeakerID(GRENDEL)
if not sm.sendAskYesNo("Are you ready? I can see that you will make a fine Magician."):
    sm.dispose()
if not sm.canHold(BEGINNER_WAND) or not sm.canHold(BEGINNER_MEDAL):
    sm.sendSayOkay("You need more inventory space.")
    sm.dispose()
sm.jobAdvance(MAGICIAN)
if not AutoAbilityModule.isOn(chr):
    sm.setSTR(BASE_STAT)
    sm.setDEX(BASE_STAT)
    sm.setLUK(BASE_STAT)
    sm.setINT(MAIN_STAT)
    sm.setAP(BASE_STAT + chr.getLevel() * AP_PER_LEVEL - (BASE_STAT * 3 + MAIN_STAT))
sm.giveItem(BEGINNER_WAND)
sm.giveItem(BEGINNER_MEDAL)
sm.completeQuest(parentID)
sm.sendNext("With this, you will be able to use a wide variety of magic skills. I gave you a bit of #bSP#k, so try learning a skill. If possible, try to learn some #battack magic#k.")
sm.sendSay("But remember, skills aren't everything. Your stats should support your skills as a Magician, also. Magicians use INT as their main stat, and LUK as their secondary stat. If raising stats is difficult, just use #bAuto-Assign#k.")
sm.sendSay("I have nothing more to teach you. In order to become a wiser Magician, you'll need to work hard on your own.")
sm.dispose()
