# [Guild Castle] Confronting the Puppet of Greed (66656) - the hunt of Grader's subordinates, then the fight with his puppet
BOX_CLOSEABLE = 36
BOX = 37
GRADER = 9401596
HUNT = 870001100

sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(GRADER)
sm.sendNext("#face0#I do appreciate that you challenged me so foolishly... ")
sm.setSpeakerType(4)
sm.setSpeakerID(GRADER)
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(GRADER)
if sm.sendAskAccept2("#face1#We shall see how long you can remain on your feet!\r\n\r\n#b*When you accept, the battle with Grader's subordinate will start."):
    sm.warpInstanceIn(HUNT, 0)
sm.dispose()
