# 36847 [Temple of Time] Seeking Lost Memories - start
BOX_CLOSEABLE = 36
REN = 3006670
SERPENTS_HEARTWATERS = 993267333
MEMORY_KEEPERS_ROOM = 270010111

sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(REN)
sm.sendNext("#face7##fc0xFFbfbfbf#(The day this adventure began...has to be the day I said goodbye to Saya...)")
if not sm.sendAskYesNo("#face7##fc0xFFbfbfbf#(After all this time... It would be good to visit the home Saya and I shared, if only for a while...)\r\n\r\n#b(* If you accept, you'll move to the Serpent's Heartwaters.)"):
    sm.dispose()
sm.setQuestEx(parentID, "rMap", str(MEMORY_KEEPERS_ROOM))
sm.warp(SERPENTS_HEARTWATERS)
sm.dispose()
