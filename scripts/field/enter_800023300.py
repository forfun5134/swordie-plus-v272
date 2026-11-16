# Berserk Nine-Tailed Fox : Kurama's Mind (800023300)
KURAMA_S_FEAR = 9400045
FIGHT_SECONDS = 1800

sm.createClock(0, 0, FIGHT_SECONDS)
field = chr.getField()
if field.getLifeByTemplateId(KURAMA_S_FEAR) is None:
    pos = field.getRandomPosOnWalkableFoothold(30, False)
    sm.spawnMob(KURAMA_S_FEAR, pos.getX(), pos.getY())
sm.dispose()
