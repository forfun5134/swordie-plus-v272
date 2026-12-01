# Specter Blast room portals (the upstream Dungeon Map graph, with back and side ways). Every way is open during a run
# (SpecterBlast#roomOpen: the rooms' Specters can be skipped, as on KMS); outside a run the portals don't move you.
from net.swordie.ms.client.character.events import SpecterBlast


def go(target, forward):
    if forward and SpecterBlast.runOf(chr) is not None and not SpecterBlast.roomOpen(chr):
        sm.chat("The way ahead only opens during a Specter Blast run.")
        sm.dispose()
    else:
        SpecterBlast.leaveRoom(chr)  # the Dungeon Map's COMPLETE on this room (GMS op 2643, 1)
        sm.warp(target, 0)
        SpecterBlast.showBar(chr)  # the champion bar and Dungeon Map (specterBlast.enabled, on by default)
    sm.dispose()
