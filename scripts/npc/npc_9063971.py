# Inside the Mind (9063971), Where the Mind Blooms (993301700): into Specter Blast, alone or as a party of two.
from net.swordie.ms.world.field.instance.instancehelper.events import SpecterBlastInstanceHelper as SB

MAX_PLAYERS = 2
INTRO = ("Gaon and Keira have been dragged into the Mental Realm after clashing with the Spectre Legion.\n"
         "Defeat all the Spectres and escape the Mental Realm!")
ENTER = 1
LEAVE = 2

answer = sm.sendNext(INTRO + "\n\n#L1#Enter #bInside the Mind#k.#l\n#L2#Leave Where the Mind Blooms.#l")
if answer == ENTER:
    if chr.getParty() is not None and not sm.isPartyLeader():
        sm.sendSayOkay("Only the party leader can take the party in.")
    elif chr.getParty() is not None and sm.getPartySize() > MAX_PLAYERS:
        sm.sendSayOkay("Specter Blast is for up to %d players." % MAX_PLAYERS)
    else:
        sm.warpInstanceIn(SB.ENTRANCE, 0, True)
elif answer == LEAVE:
    sm.warp(sm.getReturnField(), 0)
sm.dispose()
