# 38810 [Heliseum] Trouble at HQ
from net.swordie.ms.ext import ServerHooks

TIRON = 3001007
RECLAMATION_HQ_SURROUNDINGS_1 = 993167510

sm.setSpeakerType(4)
sm.setSpeakerID(TIRON)
sm.sendNext("Actually... Not long ago, #rSpecters launched an ambush on Reclamation HQ#k. When our soldiers were cut off, Commanders Edea and Piston went out to rescue them. *sniffle* ")
sm.sendSay("I'm sorry. #bEdea#k and #bPiston#k are more than capable, but I'm worried about the soldiers. Their numbers are dwindling...")
if sm.sendAskAccept2("First, you should support the rescue operation. I can guide you straight to the battlefield!"):
    sm.startQuest(parentID)
    if ServerHooks.isAutomated(chr):
        sm.warp(RECLAMATION_HQ_SURROUNDINGS_1)
        sm.dispose()
    sm.warpInstanceIn(RECLAMATION_HQ_SURROUNDINGS_1, 0)
sm.dispose()
