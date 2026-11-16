# Masarayu (9070100) | Ursus (Entry Map)
from net.swordie.ms.world.field.instance.instancehelper.events import UrsusInstanceHelper as UH

BOX_CLOSEABLE = 32

sm.setSpeakerID(9070100)
sm.setSpeakerType(4)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sel = sm.sendNext("#bWhat do you want?#k\r\n#L0#Party Play (Challenge with a party of 1-" + str(UH.MAX_PARTY) + ")#l\r\n"
                  "#L1#Check today's remaining attempts#l\r\n#L2#Tell me more.#l")
if sel == 0:
    blocker = UH.getEntryBlocker(chr)
    if blocker is not None:
        sm.sendSayOkay(blocker)
    else:
        UH.recordEntries(chr)
        sm.warpInstanceIn(UH.BATTLE_MAP, 0, chr.getParty() is not None)
elif sel == 1:
    sm.sendSayOkay("You can fight Ursus #b" + str(UH.getRemainingEntries(chr)) + "#k more time(s) today.")
elif sel == 2:
    sm.sendSayOkay("#e<Ursus the Mighty>#n\r\n#e-Level#n: " + str(UH.MIN_LEVEL) + " or above\r\n"
                   "#e-Players#n: 1 to " + str(UH.MAX_PARTY) + "\r\n#e-Entries#n: " + str(UH.dailyEntries()) + " entries per character per day, used when you enter\r\n"
                   "#e-Lives#n: " + str(UH.LIVES) + " shared by the group\r\n\r\nUrsus drops no items: you get Mesos by "
                   "your level and how fast you win (rank SSS to E). During #bGolden Time#k (" + UH.goldenTimeDescription() + ") "
                   "the Mesos are tripled." + ("\r\n\r\n#rIt's Golden Time right now!#k" if UH.isGoldenTime() else ""))
