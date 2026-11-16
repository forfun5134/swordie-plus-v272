# Sprout Box (2634282)
BUDDING_SPROUT = 3700703
BUDDING_POT_LABEL_RING = 1115342

if sm.canHold(BUDDING_SPROUT) and sm.canHold(BUDDING_POT_LABEL_RING):
    sm.consumeItem()
    sm.giveItem(BUDDING_SPROUT)
    sm.giveItem(BUDDING_POT_LABEL_RING)
sm.dispose()
