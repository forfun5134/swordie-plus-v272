# [Theme Dungeon] Ellinel Fairy Academy, handed in at Fanzy (1040002): the shared end of the class versions that had
# no end script of their own (2026-11-18; Dual Blade's 32153 was the one found). Run with execfile from q<id>e.py.
#
# Each class version takes the Recommendation Letter (4032375) its job instructor gives when it starts (Act.img
# item -1), and no start script here gives it, so the hand-in failed with "You don't have the items needed". It is
# given here first when missing. Fairynappers (32101) needs record 32147 = "1", which the official end sets; it is
# set, and 32101 started, as q32151e.py does.
FANZY = 1040002
RECOMMENDATION_LETTER = 4032375
ELLINEL_FAIRY_ACADEMY_NEXT = 32147
FAIRYNAPPERS = 32101

sm.setSpeakerID(FANZY)
sm.sendNext("Are you the one I invited to help with the ruckus at the Ellinel Fairy Academy?")
sm.setPlayerAsSpeaker()
sm.sendSay("Um, of course?")
sm.setSpeakerID(FANZY)
sm.sendSay("You don't look as strong as I'd hoped. But, you're famous, so I'll leave it to you.")
if not sm.hasItem(RECOMMENDATION_LETTER):
    sm.giveItem(RECOMMENDATION_LETTER)
if sm.completeQuest(parentID):
    sm.setQRValue(ELLINEL_FAIRY_ACADEMY_NEXT, "1")
    if not sm.hasQuest(FAIRYNAPPERS) and not sm.hasQuestCompleted(FAIRYNAPPERS):
        sm.startQuestNoCheck(FAIRYNAPPERS)
sm.dispose()
