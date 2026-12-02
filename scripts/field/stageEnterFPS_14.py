# FPS Game from Floor 14 of Oz Tower
#

from net.swordie.ms.client.character import Gun
from net.swordie.ms.client.partyquests.towerofoz import OzTowerModule
from net.swordie.ms.constants import OzConstants

OzTowerModule.startFpsClock(chr)
sm.lockInGameUI(True, False)
sm.hideUser(True)
OzTowerModule.showFpsStart(chr)

gun = Gun.getByName("shotgun")
chr.setGun(gun)
gun.updateGunToChar(chr)
gun.updateAmmoToChar(chr)

party_size = 1
if chr.getParty() is not None:
    party_size = sm.getPartySize()

instance = chr.getInstance()
if instance is not None:
    if not instance.hasProperty("F14_Inited"):
        instance.addProperty("F14_Inited", True)
        for _ in range(party_size):
            for bat in OzConstants.F14_BATS:
                pos = bat.getRight()
                sm.spawnMob(bat.getLeft(), pos.getX(), pos.getY(), False)
