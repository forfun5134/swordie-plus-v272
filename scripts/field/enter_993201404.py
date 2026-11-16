# Empress Road : Somewhere in Ereve (993201404) - [Alliance] Mishaps in Ereve (23199), last scene
OZ = 1541224
IRENA = 1541225
ECKHART = 1541226
HAWKEYE = 1541227
NEINHEART = 1541230
CYGNUS = 1541231
MIHILE = 3006475
BOX_FLIP_CLOSEABLE = 56
BOX_CLOSEABLE = 36
NEINHEART_SCENE = 3003651
BOX_FLIP = 57
CYGNUS_SCENE = 3006263
ALLIANCE_MISHAPS_IN_EREVE = 23199
EREVE = 130090000
sm.lockInGameUI(False, True)
sm.lockInGameUI(True, False)
sm.blind(True, 255, 0, 0, 0, 0)
oz = sm.sendNpcController(OZ, 388, -113)
sm.showNpcSpecialActionByObjectId(oz, "summon", 0)
irena = sm.sendNpcController(IRENA, -235, 30, False)
sm.showNpcSpecialActionByObjectId(irena, "summon", 0)
eckhart = sm.sendNpcController(ECKHART, -392, -129, False)
sm.showNpcSpecialActionByObjectId(eckhart, "summon", 0)
hawkeye = sm.sendNpcController(HAWKEYE, 290, 65)
sm.showNpcSpecialActionByObjectId(hawkeye, "summon", 0)
neinheart = sm.sendNpcController(NEINHEART, -109, 32, False)
sm.showNpcSpecialActionByObjectId(neinheart, "summon", 0)
cygnus = sm.sendNpcController(CYGNUS, -5, 31)
sm.showNpcSpecialActionByObjectId(cygnus, "summon", 0)
mihile = sm.sendNpcController(MIHILE, 216, 33)
sm.showNpcSpecialActionByObjectId(mihile, "summon", 0)
sm.forcedFlip(True)
sm.zoomCamera(0, 1500, 0, 4, 50)
sm.sendDelay(800)
sm.blind(False, 0, 0, 0, 0, 1200)
sm.sendDelay(1800)
sm.setSpeakerType(3)
sm.setParam(BOX_FLIP_CLOSEABLE)
sm.setColor(1)
sm.sendNext("Awakened...?")
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(NEINHEART_SCENE)
sm.sendSay("#face0#Yes. Against all expectation and even the proscriptions of fate, when faced with such a terrible situation, Empress Cygnus awakened... as a #bTranscendent in Waiting#k.")
sm.sendSay("#face0#The Empress was never intended to inherit the mantle of Transcendent. We've since learned that one of her descendants was fated to become the fourth Transcendent far in the future. ")
sm.sendSay("#face0#But the Empress was able to harness the latent potential within her, awakening it before anyone could have predicted... Now she is capable of wielding some measure of a Transcendent's power, even though she is not a full Transcendent herself.")
sm.setParam(BOX_FLIP)
sm.sendSay("She isn't hurt, is she?")
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(CYGNUS_SCENE)
sm.sendSay("#face0#Don't worry. I am well.")
sm.sendSay("#face0#I'm just grateful that the awakened power allowed me to revive Shinsoo.")
sm.setParam(BOX_FLIP)
sm.sendSay("Then Shinsoo is...?")
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(NEINHEART_SCENE)
sm.sendSay("#face0#Shinsoo is well, but she was worried that her presence would affect Empress Cygnus's powers in some way and decided to depart from Ereve for a time.")
sm.setParam(BOX_FLIP)
sm.sendSay("That's a relief.")
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(NEINHEART_SCENE)
sm.sendSay("#face0#...")
sm.sendSay("#face0#We originally intended to limit this information to the Knights... but it's clear that we won't be able to keep it secret forever. We'll need to brace ourselves for any consequences when the Empress's powers become wildly known.")
sm.sendSay("#face0#However, we cannot allow these unexpected events to ensnare us with indecision. We must not forget the foe before us in our haste to prepare for possible foes in the future.")
sm.sendSay("#face0#That is all I wished to discuss. Don't worry... Just act as you've always done, and I'm sure all will be well.")
sm.blind(True, 255, 0, 0, 0, 500)
sm.sendDelay(500)
sm.lockInGameUI(False, True)
sm.completeQuest(ALLIANCE_MISHAPS_IN_EREVE)
sm.sendNpcController(oz, False)
sm.sendNpcController(irena, False)
sm.sendNpcController(eckhart, False)
sm.sendNpcController(hawkeye, False)
sm.sendNpcController(neinheart, False)
sm.sendNpcController(cygnus, False)
sm.sendNpcController(mihile, False)
sm.warp(EREVE)
sm.dispose()
