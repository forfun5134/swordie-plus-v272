# Moonlight Bamboo Grove : Test of Obsession (800024001)
BOX = 37
KAPPA = 9111018
BOX_FLIP = 57
TEST_OF_OBSESSION = 800024100

sm.lockInGameUI(True, False)
sm.setSpeakerType(3)
sm.setParam(BOX)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(KAPPA)
sm.sendSay("#face0#Allow me to expla-- Why are you looking at me like that? Err... right. Here's your hint, then: #b'cast aside your obsession!'#k")
sm.setParam(BOX_FLIP)
sm.sendSay("Could you... (Gulps) Be more specific?")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(KAPPA)
sm.sendSay("#face0#Ahem. #bYou'll see a simple path#k through this winding maze if you just #bcast aside your obsession.#k Does that path right there lead straight to the exit? Maybe! Maybe it doesn't matter.")
sm.setParam(BOX_FLIP)
sm.sendSay("Hmm...")
sm.lockInGameUI(False, True)
sm.warp(TEST_OF_OBSESSION)
sm.dispose()
