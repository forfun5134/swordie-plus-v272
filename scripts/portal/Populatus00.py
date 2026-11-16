# Papulatus portal (Deep Inside the Clocktower): the Silent Crusade map while that quest is on, else the boss window,
# whose Enter button does the entry (BOSS_UI_REQUEST, BossUiEntry and boss-ui-entries.tsv)
SILENT_CRUSADE_QUEST = 1662
SILENT_CRUSADE_PAPULATUS = 931050427
SILENT_CRUSADE_TIME = 6 * 60
CLOCKTOWER = 220080000
PAPULATUS = 22  # BossParty.img order

if sm.hasQuest(SILENT_CRUSADE_QUEST):
    sm.warpInstanceIn(SILENT_CRUSADE_PAPULATUS)
    sm.setInstanceTime(SILENT_CRUSADE_TIME, CLOCKTOWER)
else:
    sm.openBossUi(PAPULATUS)
    sm.dispose()
