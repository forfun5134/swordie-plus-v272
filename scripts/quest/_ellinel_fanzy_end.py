# [Theme Dungeon] Ellinel Fairy Academy, handed in at Fanzy (1040002): the shared end of the class versions that had
# no end script of their own. Run with execfile from q<id>e.py.
#
# Fairynappers (32101) needs record 32147 = "1", which the official end sets; it is set, and 32101 started, as
# q32151e.py does. The Recommendation Letter the hand-in takes comes with the quest's start (q<id>s.py).
FANZY = 1040002
ELLINEL_FAIRY_ACADEMY_NEXT = 32147
FAIRYNAPPERS = 32101

sm.setSpeakerID(FANZY)
sm.sendNext("Are you the one I invited to help with the ruckus at the Ellinel Fairy Academy?")
sm.setPlayerAsSpeaker()
sm.sendSay("Um, of course?")
sm.setSpeakerID(FANZY)
sm.sendSay("You don't look as strong as I'd hoped. But, you're famous, so I'll leave it to you.")
if sm.completeQuest(parentID):
    sm.setQRValue(ELLINEL_FAIRY_ACADEMY_NEXT, "1")
    if not sm.hasQuest(FAIRYNAPPERS) and not sm.hasQuestCompleted(FAIRYNAPPERS):
        sm.startQuestNoCheck(FAIRYNAPPERS)
sm.dispose()
