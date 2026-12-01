# Stone Colossus Heart (240093310, the [Stone Colossus] Colossal Clean Up 7 copy; also 240093300's first-enter
# script): Map.wz has no Tarantulus in 240093310's life, so this first-enter script brings it in. Where: 240093300's
# own Tarantulus spawn (8800400 at 420, 56). Not when one is already there (240093300 spawns it from its life).
TARANTULUS = 8800400

if not sm.hasMobsInField():
    sm.spawnMob(TARANTULUS, 420, 56, False)
sm.dispose()
