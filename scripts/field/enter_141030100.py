# Riena Strait : Underwater Ice Cave 1 (141030100)
SEAL_OF_EVIL = 32183
SEAL_SKINS_SEEN = 32194

if sm.hasQuest(SEAL_OF_EVIL) and sm.getQRValue(SEAL_SKINS_SEEN) != "2":
    sm.setQRValue(SEAL_SKINS_SEEN, "2")
    sm.sendDelay(1000)
    sm.setSpeakerType(3)
    sm.setParam(57)
    sm.setColor(1)
    sm.sendNext("Are those the Possibly-Evil Seals? I suppose I'll take a closer look...")
    sm.sendSay("Wait, something's off.")
    sm.sendSay("Those are seal skins they're wearing, but those are no seals!")
