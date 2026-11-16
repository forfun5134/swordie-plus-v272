# The Spiritwilds : Raccoon Hilltop (800020006)
BUNBUKU_TANUKI = 9111010
BOX = 37
BUNBUKU_TANUKI_S_DETERMINATION = 58725
BOX_FLIP = 57
RACCOON_HILLTOP = 800020007
ASK_BUNBUKU_GET_REVENGE_ON = "Bunbuku get revenge on Humans! So much angry-angry. So much hurts. Bunbuku get strong and make Humans pay!\r\n#L0# #bEncourage #p9111010# to seek revenge.#l#k\r\n#L1# #bConvince #p9111010# that revenge is not the answer.#l#k"
ASK_BUNBUKU_GET_REVENGE_ON_RIGHT = 1
MEETING_WITH_BUNBUKU_TANUKI = 58724
CLEAR_EXP = 5377700

if sm.hasQuestCompleted(BUNBUKU_TANUKI_S_DETERMINATION):
    sm.dispose()
sm.completeQuestNoCheck(BUNBUKU_TANUKI_S_DETERMINATION)
sm.setQuestEx(MEETING_WITH_BUNBUKU_TANUKI, "state1", "mercy")
sm.showClearStageExpWindow(CLEAR_EXP)
sm.lockInGameUI(True, False)
bunbuku_tanuki = sm.sendNpcController(BUNBUKU_TANUKI, 805, -30)
sm.showNpcSpecialActionByObjectId(bunbuku_tanuki, "summon", 0)
sm.showNpcSpecialActionByObjectId(bunbuku_tanuki, "die1", 0)
sm.blind(True, 255, 0, 0, 0, 0)
sm.sendDelay(1200)
sm.blind(False, 0, 0, 0, 0, 1000)
sm.sendDelay(1400)
sm.setSpeakerType(3)
sm.setParam(BOX)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(BUNBUKU_TANUKI)
sm.sendNext("......")
sm.sendSay("...You different from other Humans.")
sm.sendSay("...Here. We don't want-need this anymore. Take it, Human.")
sm.sendDelay(1500)
sm.avatarOriented("Effect/OnUserEff.img/getFire/")
sm.sendNext("But the other Humans... must punish! They torment us, drove from home-home!")
while sm.sendNext(ASK_BUNBUKU_GET_REVENGE_ON) != ASK_BUNBUKU_GET_REVENGE_ON_RIGHT:
    pass
sm.setQuestEx(BUNBUKU_TANUKI_S_DETERMINATION, "state", "mercy")
sm.setParam(BOX_FLIP)
sm.sendNext("Stop it. Revenge doesn't help anyone.")
sm.sendSay("If you attack the Humans, they'll strike back and this will go on and on forever.")
sm.sendDelay(500)
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(BUNBUKU_TANUKI)
sm.sendNext("Tradition says get tooth for tooth! Bunbuku make Humans pay-pay.")
sm.showNpcSpecialActionByObjectId(bunbuku_tanuki, "jump", 0)
sm.sendDelay(600)
sm.showNpcSpecialActionByObjectId(bunbuku_tanuki, "jump", 0)
sm.sendDelay(600)
sm.showNpcSpecialActionByObjectId(bunbuku_tanuki, "jump", 0)
sm.sendNext("I make #rHumans shed tears of blood#k, just like blood-tears shed by thousands of fellow raccoons!")
sm.moveNpcByObjectId(bunbuku_tanuki, False, 300, 150)
sm.sendDelay(2000)
sm.sendNpcController(bunbuku_tanuki, False)
sm.sendDelay(500)
sm.setParam(BOX_FLIP)
sm.sendNext("......")
sm.lockInGameUI(False, True)
sm.warp(RACCOON_HILLTOP)
sm.dispose()
