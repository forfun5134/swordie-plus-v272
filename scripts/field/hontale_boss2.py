# 240060100 ~ 240060102
BASE_MAP = 240060100

NORMAL = 0
HARD = 1
EASY = 2
HEAD_X, HEAD_Y = -350, 260
EASY_APPROACHING = "A gigantic creature is approaching from the deep cave."
CHAOS_APPROACHING = "An enormous creature is approaching from the deep cave."

diff = field.getId() - BASE_MAP
ht = 8810001 + diff * 100
if diff == HARD:
    sm.blueChatToField(CHAOS_APPROACHING)
    sm.spawnMob(ht, HEAD_X, HEAD_Y, False, 3300000000)
elif diff == EASY:
    sm.blueChatToField(EASY_APPROACHING)
    sm.spawnMob(ht, HEAD_X, HEAD_Y)
else:
    sm.spawnMob(ht, -380, 230)
