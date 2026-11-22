# Beyond Burning (Event List 2/0, window 1663): write its start record and show its window.
from net.swordie.ms.client.character import BurningGifts, BurningModule

BurningModule.prepareBeyondWindow(chr)
BurningGifts.syncBeyond(chr)

cs = chr.getAvatarData().getCharacterStat()
if BurningModule.isBurningNow(cs):
    sm.openUI(1663)
else:
    result = BurningModule.startBurning(chr, BurningModule.TYPE_BEYOND)
    if result is None:
        BurningGifts.syncBeyond(chr)
        sm.openUI(1663)
    else:
        sm.sendSayOkay(str(result))
