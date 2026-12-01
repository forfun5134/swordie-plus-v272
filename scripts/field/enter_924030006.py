# Hidden Street : Near the Forest Crossroad (924030006)
BOX_FLIP = 57
BOX = 37
VALERIE = 2210015
CROSSROAD = 240010400
IT_AINT_NATURAL = 31331

if not sm.hasQuest(IT_AINT_NATURAL):
    sm.dispose()
# The scene's pauses (sendDelay) are answered by the client only while the UI is locked for a scene: without the lock
# the first one never came back and the screen stayed black (2026-11-22).
sm.lockInGameUI(True, False)
sm.blind(True, 255, 0, 0, 0, 0)
sm.zoomCamera(0, 1500, 0, -50, 300)
sm.sendDelay(1000)
sm.blind(False, 0, 0, 0, 0, 800)
sm.sendDelay(1000)
sm.setSpeakerType(3)
sm.setParam(BOX_FLIP)
sm.setColor(1)
sm.sendNext("#fc0xFFbfbfbf#(This looks like the part of Minar Forest that Tatamo told me about...)")
sm.sendSay("#fc0xFFbfbfbf#(So the Explorer Base is... that way?)")
sm.zoomCamera(0, 1500, 3000, 600, 400)
sm.forcedMove(False, 700)
sm.sendDelay(3000)
sm.sendDelay(1000)
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(VALERIE)
sm.sendNext("Oh? You're...")
sm.sendDelay(1000)
sm.sendNext("Lethe! Wow! I totally didn't expect to see YOU here! ")
sm.sendSay("Oh... uh... You don't know who I am, do you? I guess you just felt like crew because you're so famous.")
sm.sendSay("Oh well, it's water under the ship! We'll be proper crewmates before we know it!")
sm.sendSay("I am #bValerie#k the Pirate! \r\nI may be working as an explorer right now... but someday I'll be Captain Kyrin's first mate!")
sm.sendSay("But what are you doing here, Lethe? ")
sm.sendDelay(1000)
sm.sendNext("Seriously?! You're investigating the Stone Colossus on behalf of Chief Tatamo of Leafre?")
sm.sendSay("Wow, that's amazing! That's precisely why we're here too!")
sm.blind(True, 255, 0, 0, 0, 500)
sm.sendDelay(500)
sm.lockInGameUI(False, False)
sm.warp(CROSSROAD)
sm.dispose()
