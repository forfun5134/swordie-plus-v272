# Zakum door (ps00): opens the boss window. Its Enter button (BOSS_UI_REQUEST, BossUiEntry and boss-ui-entries.tsv)
# does the entry: Easy and Normal go straight to the altar, Chaos through the waiting room 211042500 where Adobis
# starts the fight (boss-waiting-rooms.tsv). Zakum is called on the altar with the Eye of Fire (ZakumInstanceHelper).
ZAKUM = 1  # BossParty.img order

sm.openBossUi(ZAKUM)
sm.dispose()
