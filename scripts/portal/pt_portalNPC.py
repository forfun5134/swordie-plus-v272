# The exit portal of the Von Leon Audience Room, on top of the Lion King Guardian Statue (9091005). While Von Leon is
# alive, walking into it only gives the GMS hint, and clicking the statue asks to leave. Once he's defeated, walking
# into it asks the statue's question too.
from net.swordie.ms.constants import BossConstants, FieldConstants
from net.swordie.ms.scripts import ScriptType

ENTRY_STATUE = 2161005  # Lion King Guardian Statue in the corridor: the entry question
EXIT_STATUE = 9091005
VON_LEONS = (BossConstants.VON_LEON_EASY, BossConstants.VON_LEON_NORMAL, BossConstants.VON_LEON_HARD)

fieldId = sm.getFieldID()
if not FieldConstants.isVonLeonField(fieldId):
    sm.openNpc(ENTRY_STATUE)
    sm.dispose(ScriptType.Portal)
elif any(sm.hasMobsInField(fieldId, mob) for mob in VON_LEONS):
    sm.systemMessage("Battle is in progress. Click the portal if you would like to exit.")
    sm.dispose()
else:
    sm.openNpc(EXIT_STATUE)
    sm.dispose(ScriptType.Portal)
