# Another Informant (2143004) | Knight Stronghold, Cygnus Garden: opens the boss window, whose Enter button does the entry
# (BOSS_UI_REQUEST, BossUiEntry and boss-ui-entries.tsv); inside the fight map he asks to leave
from net.swordie.ms.constants import BossConstants

CYGNUS = 12  # BossParty.img order
CYGNUS_ENTRANCE = 271040000

if sm.getFieldID() == BossConstants.CYGNUS_EASY_MAP or sm.getFieldID() == BossConstants.CYGNUS_NORMAL_MAP:
    if sm.sendAskYesNo("Would you like to leave the fight?"):
        sm.warpInstanceOut(CYGNUS_ENTRANCE, 0)
else:
    sm.openBossUi(CYGNUS)
sm.dispose()
