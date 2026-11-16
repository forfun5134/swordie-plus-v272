# 32144 [Theme Dungeon] Ellinel Fairy Academy (Fanzy, end)
execfile("scripts/quest/_dialogue.py")

FANZY = 1040002
ELLINEL_FAIRY_ACADEMY_NEXT = 32147

npcSpeaker(FANZY)
sm.sendNext("Are you the one I invited to help with the ruckus at the Ellinel Fairy Academy?")
npcSpeaker(FANZY, NOT_CANCELLABLE | PLAYER_SPEAKS)
sm.sendSay("Um, of course?")
npcSpeaker(FANZY)
sm.sendSay("You don't look as strong as I'd hoped. But, you're famous, so I'll leave it to you.")
sm.setQRValue(ELLINEL_FAIRY_ACADEMY_NEXT, "")
sm.completeQuest(parentID)
sm.dispose()
