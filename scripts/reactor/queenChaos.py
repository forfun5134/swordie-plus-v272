# Chaos Crimson Queen's throne (reactor 1058019, states 0-4): each of the first three hits gets her line, the fourth wakes her
HIT_LINES = {
    1: (5120099, "My, my, what adorable guests! "),
    2: (5120100, "Such insolence! You dare enter the royal palace?! "),
    3: (5120101, "I guess you didn't know that this would be your grave."),
}
LINE_SECONDS = 3
WAKE_HITS = 4

reactor.incHitCount()
hits = reactor.getHitCount()
if hits in HIT_LINES:
    item, text = HIT_LINES[hits]
    sm.getField().broadcastBlowWeather(item, text, LINE_SECONDS, True)
if hits == WAKE_HITS:
    sm.spawnMobAppearing(8920002, 41, 135, 140000000000, 12)
    sm.removeReactor()
