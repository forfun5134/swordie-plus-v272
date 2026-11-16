# Netherworld Altar Statue (2144017) | Arkarium's entrance: opens the boss window, whose Enter button does the entry
# (BOSS_UI_REQUEST, BossUiEntry and boss-ui-entries.tsv); inside the fight map it asks to leave
from net.swordie.ms.constants import BossConstants
from net.swordie.ms.client.character.skills.temp import CharacterTemporaryStat

ARKARIUM = 9  # BossParty.img order

sm.setSpeakerID(2144017)
if sm.getFieldID() == BossConstants.ARKARIUM_EASY_FIELD or sm.getFieldID() == BossConstants.ARKARIUM_NORMAL_FIELD:
    if sm.sendAskYesNo("Would you like to leave the fight?"):
        sm.removeCTS(CharacterTemporaryStat.DeathMark)
        sm.warpInstanceOut(272020110, 0)
else:
    sm.openBossUi(ARKARIUM)
sm.dispose()
