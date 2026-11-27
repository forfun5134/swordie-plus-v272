# Lethe story: [Lethe] The Fel King. Start
execfile("scripts/quest/_lethe_story.py")
MAP_993299702 = 993299702

sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(lethe())
if not sm.sendAskYesNo("#face0##fc0xFFbfbfbf#(The researcher told me where to find Fel.)\r\n\r\n#b(* Accept to continue your search for Fel.)"):
    sm.dispose()
sm.warp(MAP_993299702)
