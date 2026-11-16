# id 450001000 (Lake of Oblivion : Nameless Town), field 450001000
# the first time a 5th job character of level 200+ arrives with the Vanishing Journey story still
# open, Chief Legato offers to skip it (ArcaneRiverSkipModule.offerOnArrival, npc/arcaneSkipLegato.py).
from net.swordie.ms.ext import ServerHooks

ARRIVAL_RECORD = 34124
ARRIVAL_SCENE = 993063090
if sm.getQuestEx(ARRIVAL_RECORD, "000") != "2" and not ServerHooks.isAutomated(chr):
    sm.warp(ARRIVAL_SCENE)
    sm.dispose()
sm.offerArcaneSkipOnArrival()
