# Unfamiliar Hillside (874010300): five Oda Scouts, three of them drop Oda Scout's Recon Log; Yukimori takes them (A Fresh Start).
ODA_SCOUT = 9602577
RECON_LOG = 4037454
LOGS_DROPPED = 3
SCOUTS = 5
TIME_LIMIT = 1200
HILLSIDE = 874010017

sm.setInstanceTime(TIME_LIMIT, HILLSIDE)
for killed in range(SCOUTS):
    scout = sm.waitForMobDeath(ODA_SCOUT)
    if killed < LOGS_DROPPED:
        sm.dropItem(RECON_LOG, scout.getPosition().getX(), scout.getPosition().getY())
