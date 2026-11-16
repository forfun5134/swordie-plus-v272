# 58731 [Mushroom Shrine Tales] Restoring the Balance - start
BOX = 37
IBARAKI = 9111011
BOX_FLIP = 57
BOX_FLIP_CLOSEABLE = 56
PERILOUS_PATH = 800021010

sm.setSpeakerType(3)
sm.setParam(BOX)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(IBARAKI)
sm.sendNext("#face0# Thanks for the assist, pal! I'm Ibaraki. An Oni, if the horns didn't give it away. Hey! My eyes are down here. ")
sm.setParam(BOX_FLIP)
sm.sendSay("An Oni? I don't really see the resemblance. You look like Human... mostly.")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(IBARAKI)
sm.sendSay("#face0# That's 'cuz I live with Humans, buddy.  Yokai's gotta work if he wants to eat! Well, if he doesn't wanna eat Humans! Hah! Mostly kidding.")
sm.setParam(BOX_FLIP)
sm.sendSay("An Oni living with Humans? That's amazing. I thought Yokai and Humans hated each others' guts? ")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(IBARAKI)
sm.sendSay("#face0# Yeah, well... I got a little help blending in from my best buddy Gyuki.")
sm.sendSay("#face0# Anyways, it's been a while, so I thought I'd visit the old hometown. See what's cookin'. Turns out all of my buddies have gone a lotta-bit crazy, and I'm afraid I'm gonna have to put 'em down.")
sm.setParam(BOX_FLIP_CLOSEABLE)
selection = sm.sendNext("\r\n#L0# I'll help you.#l\r\n#L1# Aren't these your people? #l")
if selection != 0:
    sm.dispose()
sm.setParam(BOX_FLIP)
sm.sendNext("Let me help you. I heard these Oni have gone berserk and are scattering Kamuna's lifeforce, or something. I'm here to stop them!")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(IBARAKI)
sm.sendSay("#face0#Great! This'll be a lot quicker with a partner. Probably still pretty messy though.")
sm.startQuest(parentID)
sm.warp(PERILOUS_PATH)
sm.dispose()
