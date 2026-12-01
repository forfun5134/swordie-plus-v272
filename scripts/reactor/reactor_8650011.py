# The stone table (stonetable, reactor 8650011), East Tower (811000018) - [Princess No] Investigating Hieizan (58913)
# Ayame sends you to "locate the altar hidden deep within" Hieizan, where you'll find the Matsuyama Family Mirror
# (4034130), which nothing else gives. Hieizan's only other clickable object is the bush at East Tower Bell, which
# gives the next quest's item (reactor_8650013); this stone table is taken to be the altar (inferred).
INVESTIGATING_HIEIZAN = 58913
MIRROR = 4034130

if sm.getFieldID() == 811000018 and sm.hasQuest(INVESTIGATING_HIEIZAN) and not sm.hasItem(MIRROR):
    if sm.canHold(MIRROR, 1):
        sm.giveItem(MIRROR)
    else:
        sm.chat("Make room in your Etc inventory.")
