# Hidden Street : Strange Path (993217311)
BOX_FLIP = 45
STARLING = 1541300
STARLING_NPC = 1541304
BOX_FLIP_57 = 57
STRANGER_AT_THE_GATE = 36652
REWARD_KEY = "reward"
HP_POTION = 2000026
MP_POTION = 2000029
POTION_COUNT = 100
STRANGER_EXP = 11898969
RELIC_EXCAVATION_CAMP = 102040200

if sm.hasQuestCompleted(STRANGER_AT_THE_GATE):
    sm.dispose()
sm.lockInGameUI(True, False)
sm.blind(True, 255, 0, 0, 0, 0)
sm.sendDelay(1200)
sm.zoomCamera(0, 1000, 0, -307, 115)
starling = sm.sendNpcController(STARLING_NPC, -500, 160, False)
sm.showNpcSpecialActionByObjectId(starling, "summon", 0)
sm.showNpcSpecialActionByObjectId(starling, "stand1", -1)
sm.forcedFlip(True)
sm.blind(False, 0, 0, 0, 0, 1000)
sm.sendDelay(1400)
sm.showFadeTransition(500, 0, 1500)
sm.removeOverlapScreen(500)
sm.sendDelay(1000)
sm.setSpeakerType(3)
sm.setParam(BOX_FLIP)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(STARLING)
sm.sendNext("#face0#Phew, I couldn't have made it without you. Thanks.")
sm.setParam(BOX_FLIP_57)
sm.sendSay("What's going on here? From the Sharenian ruins that somehow remain, to monsters I've never seen before... It's full of mystery.")
sm.setParam(BOX_FLIP)
sm.setInnerOverrideSpeakerTemplateID(STARLING)
sm.sendSay("#face0#Unfortunately, I don't know much either. There aren't many records on Sharenian. However, it's said that they were so great at magic that they were called the 'civilization of sorcery,' so it wouldn't be surprising if there are secrets that we don't yet recognize. With regard to what you thought, maybe they have the ability to maintain the appearance of the past.")
sm.setParam(BOX_FLIP_57)
sm.sendSay("But Starling, there's something else strange. I felt demonic energy from the monsters I fought. It's the same energy I feel from the skeletons at the excavation site. Those skeletons were Sharenian soldiers who were awakened by demonic power in the past. If this is the past... those skeletons shouldn't exist.")
sm.setParam(BOX_FLIP)
sm.setInnerOverrideSpeakerTemplateID(STARLING)
sm.sendSay("#face0#(The architectural style and the foreign atmosphere... Looking at that statue, this must be the past Sharenian. The monster's attire is definitely that of a commander who guarded a castle. If I'm right... it could be #bhim#k!)")
sm.setParam(BOX_FLIP_57)
sm.sendSay("Why are you looking at me like that, Starling?")
sm.setParam(BOX_FLIP)
sm.setInnerOverrideSpeakerTemplateID(STARLING)
sm.sendSay("#face0#I think I can tell you what I really wanted to tell you now. First, let's get out of this weird space. It may have become unstable. The crack is about to close.")
sm.blind(True, 255, 0, 0, 0, 500)
sm.sendDelay(1000)
sm.sendNpcController(starling, False)
sm.giveItem(HP_POTION, POTION_COUNT)
sm.giveItem(MP_POTION, POTION_COUNT)
sm.giveExp(STRANGER_EXP)
sm.setQuestEx(STRANGER_AT_THE_GATE, REWARD_KEY, "1")
sm.completeQuestNoCheck(STRANGER_AT_THE_GATE)
sm.warp(RELIC_EXCAVATION_CAMP)
sm.dispose()
