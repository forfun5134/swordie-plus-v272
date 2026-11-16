from net.swordie.ms.constants import FieldConstants

if FieldConstants.isVonLeonField(sm.getFieldID()):
    sm.systemMessage("Battle is in progress. Click the portal if you would like to exit.")
else:
    sm.openNpc(2161005)
sm.dispose()
