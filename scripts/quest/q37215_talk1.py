# Lethe story: [Lethe] To Maple World, the Orange Mushroom warrant
execfile("scripts/quest/_lethe_story.py")

sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(lethe())
sm.sendNext("#face0##fc0xFFbfbfbf#(A warrant for a beast called Orange Mushroom?)")
sm.sendSay("#face0##fc0xFFbfbfbf#(So that's the name of these strange dancing shrooms.)")
sm.sendSay("#face3##fc0xFFbfbfbf#(Why does the warrant claim they're dangerous?\r\nIn aspect they resemble mewling fools.)")
sm.sendSay("#face0##fc0xFFbfbfbf#(It is no matter--or business of mine.\r\nSomeone in this town must have seen Fel.)")
mark_talk(parentID, "10121251")
