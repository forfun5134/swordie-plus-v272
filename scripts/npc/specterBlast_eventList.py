# Specter Blast's Event List entry: the way to Where the Mind Blooms, the run record and the 390-second medal.
from net.swordie.ms.world.field.instance.instancehelper.events import SpecterBlastInstanceHelper as SB

HUB = 993301700
MIN_LEVEL = 260
FIRST_SPECTER_MAP = 993301100
LAST_SPECTER_MAP = 993301702
INTRO = ("Gaon and Keira have been dragged into the Mental Realm after clashing with the Spectre Legion.\n"
         "Defeat all the Spectres and escape the Mental Realm!")
GO = 1
CLAIM = 2

best = SB.intValue(chr, SB.BEST_TIME)
medal_ready = SB.medalEarned(best) and SB.intValue(chr, SB.MEDAL_CLAIMED) != 1
menu = INTRO + "\n\n#bRuns:#k %d\n#bBest clear:#k %s\n\n#L1#Go to #bWhere the Mind Blooms#k.#l" % (
    SB.intValue(chr, SB.ENTRIES), "%d seconds" % best if best > 0 else "none yet")
if medal_ready:
    menu += "\n#L2#Claim #i%d# #t%d#.#l" % (SB.MEDAL, SB.MEDAL)

if chr.getLevel() < MIN_LEVEL:
    sm.sendSayOkay("Specter Blast is open to characters Lv. %d and above." % MIN_LEVEL)
else:
    answer = sm.sendNext(menu)
    if answer == GO:
        if not FIRST_SPECTER_MAP <= sm.getFieldID() <= LAST_SPECTER_MAP:
            sm.setReturnField()
        sm.warp(HUB, 0)
    elif answer == CLAIM and medal_ready:
        if not sm.canHold(SB.MEDAL):
            sm.sendSayOkay("Make room in your Equip inventory first.")
        else:
            sm.giveItem(SB.MEDAL)
            sm.setQRValue(SB.RECORD, SB.MEDAL_CLAIMED, "1")
sm.dispose()
