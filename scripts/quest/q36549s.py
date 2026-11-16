# 36549 [Dark Sea] When All is Said
BOX_CLOSEABLE = 36
EDEA = 2580061
BRIGHTON = 2580035
GRENDEL_THE_REALLY_OLD = 2580062
EDEA_3007163 = 3007163
OPERATIONS_CENTER = 993218074

sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(EDEA)
sm.sendNext("#face0#What a terrifying deity... You did well to defeat her, and alone at that. I'm sorry we weren't able to help you more.")
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(BRIGHTON)
sm.sendSay("#face0#That's another time you've saved my life. I'll add it to the tally.")
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(GRENDEL_THE_REALLY_OLD)
sm.sendSay("#face0#Well done. You truly deserve your moniker as the Adversary of Fate.")
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(EDEA)
sm.sendSay("#face0#...We have a mountain of leads to pursue. There's the identity of that ancient god, the World Heart's power to resist her illusions...and many more besides. But we'll have to save the discussion for when we return to Ereve.")
sm.sendSay("#face0#I daresay that we're exhausted...and I think you could use a rest as well,/n#h0#.")
sm.setSpeakerType(4)
sm.setSpeakerID(EDEA_3007163)
if not sm.sendAskYesNo("#face0#If you're ready to leave, we should head back to the Operations Center. I'll send word to the airship.\r\n\r\n#b(*Accept to return to the Operations Center.)"):
    sm.dispose()
sm.warp(OPERATIONS_CENTER)
sm.dispose()
