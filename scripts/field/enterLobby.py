# Undersea Tower of Oz : Lobby
# 992000000
from net.swordie.ms.client.partyquests.towerofoz import OzTowerModule

# the Tower of Oz records (42000-42003) are record-only (no Quest.wz quest); OzTowerModule makes them when missing
if chr is not None:
    OzTowerModule.enterLobby(chr)
