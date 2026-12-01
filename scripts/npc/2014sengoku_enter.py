# Ayame (9130100) | Hieizan Temple Plaza: opens the boss window, whose Enter button does the entry (BOSS_UI_REQUEST,
# BossUiEntry and boss-ui-entries.tsv). Level only: GMS v272 (Maplayer One) lets every boss before Arcane River but
# Root Abyss and Gollux be entered without its prerequisite quests.
from net.swordie.ms.world.field.instance.instancehelper.pq import PrincessNoInstanceHelper as PN

PRINCESS_NO = 18  # BossParty.img order

sm.setSpeakerID(9130100)
blocker = PN.getEntryBlocker(chr)
if blocker is not None:
    sm.sendSayOkay(blocker)
else:
    sm.openBossUi(PRINCESS_NO)
sm.dispose()
