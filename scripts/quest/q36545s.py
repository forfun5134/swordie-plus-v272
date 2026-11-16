# 36545 [Dark Sea] Temple of Two Faces
BOX_CLOSEABLE = 36
EDEA = 2580061
BRIGHTON = 2580035
GRENDEL_THE_REALLY_OLD = 2580062
EDEA_3007163 = 3007163
SILENT_VALLEY = 993218065

sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(EDEA)
sm.sendNext("#face0#This temple is the heart of this complex, but the ruins we saw on the way down stretch in every direction. A proper survey would take far more time than we can allow.")
sm.sendSay("#face0#And that's assuming that the spellwork doesn't stretch even farther than we've seen so far... I fear that the only prudent course is to split into two groups and cover as much ground as we can.")
sm.sendSay("#face0#Brighton, you said that ancient magic is outside your field of expertise, correct? Then I suggest that you and I search one way, while the Adversary and Grendel explore the other. ")
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(BRIGHTON)
sm.sendSay("#face0#Hm... Neinheart won't be pleased to hear that we abandoned the magical restraint at the first hurdle... But if the Adversary can't keep an eye on Grendel, then I doubt the restraint would be much help, so I'm all for it.")
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(GRENDEL_THE_REALLY_OLD)
sm.sendSay("#face0#Worry not. I shall be on my best behavior.")
sm.setSpeakerType(4)
sm.setSpeakerID(EDEA_3007163)
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(EDEA)
if not sm.sendAskYesNo("#face0#Very well. #h0#, if you agree, then Brighton and I will search the ruins near the temple while you and Grendel investigate the outskirts. We'll meet here in an hour and share what we've learned.\r\n#b(*Accept to move deeper into the ruins for further investigation.)"):
    sm.dispose()
sm.warp(SILENT_VALLEY)
sm.dispose()
