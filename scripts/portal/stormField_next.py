# Stormy Forest : White Mage's Trail 1-2 (302050100, 302050200), next00
from net.swordie.ms.connection.packet import UserPacket
NEXT_STAGE = {
    302050100: 302050200,
    302050200: 302050300,
}

next_stage = NEXT_STAGE.get(sm.getFieldID())
if next_stage is None:
    pass  # the character left the stage before this portal script ran
elif sm.hasMobsInField():
    chr.write(UserPacket.scriptProgressMessage("Eliminate all monsters and chase down the White Mage."))
    sm.systemMessage("Please eliminate all monsters in the field first.")
else:
    sm.warp(next_stage, 0)
sm.dispose()
