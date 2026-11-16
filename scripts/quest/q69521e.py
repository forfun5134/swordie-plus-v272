# 69521 [Quanah] Libae's Supercharged Weapons
BOX = 37
ALTHEA = 9201880
BOX_FLIP = 57
ALTHEA_9201914 = 9201914
BOX_CLOSEABLE = 36
LIBAE_S_LABORATORY = 693100033

sm.setSpeakerType(3)
sm.setParam(BOX)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(ALTHEA)
sm.sendNext("#face0#How was training?")
sm.setParam(BOX_FLIP)
sm.sendSay("It was interesting, but it might be too much for me right now...")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(ALTHEA)
sm.sendSay("#face0#The higher the level, the stronger the enemies you'll be facing, of course. So you'll need your weapon to keep up.")
sm.setParam(BOX_FLIP)
sm.sendSay("Do you have something in mind?")
sm.setSpeakerType(4)
sm.setSpeakerID(ALTHEA_9201914)
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(ALTHEA)
if not sm.sendAskYesNo("#face0#It'll be easier just to show you. Ready to go?\r\n\r\n#b(* If you accept, you'll travel to Libae's Laboratory.)"):
    sm.dispose()
sm.warp(LIBAE_S_LABORATORY)
sm.dispose()
