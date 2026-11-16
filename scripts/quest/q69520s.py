# 69520 [Quanah] Advanced Training
BOX = 37
ALTHEA = 9201880
BOX_FLIP = 57
ALTHEA_9201913 = 9201913
BOX_CLOSEABLE = 36
PROVING_FIELDS_ENTRANCE = 693100032

sm.setSpeakerType(3)
sm.setParam(BOX)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(ALTHEA)
sm.sendNext("#face1#Let me formally introduce myself. I'm Althea, Inspector Third Class of Quanah.")
sm.sendSay("#face0#And... I am sorry about earlier.")
sm.setParam(BOX_FLIP)
sm.sendSay("Don't worry about it. I'm fine.")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(ALTHEA)
sm.sendSay("#face1#Glad to hear it. So, #h0#, I think training here will be a little different than what you're used to.")
sm.setSpeakerType(4)
sm.setSpeakerID(ALTHEA_9201913)
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(ALTHEA)
if not sm.sendAskYesNo("#face0#Come with me. I'll show you the spot.\r\n\r\n#b(* If you accept, you'll travel to the Proving Fields entrance.)"):
    sm.dispose()
sm.warp(PROVING_FIELDS_ENTRANCE)
sm.dispose()
