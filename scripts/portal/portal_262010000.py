OBELISK_QUEST = 1572
AZWAN_REFUGE_ZONE = 262000000
REFUGE_ZONE_LEFT_PORTAL = 3  # out00, the portal back to the Obelisk

if sm.hasQuest(OBELISK_QUEST):
    sm.systemMessage("You can't enter the Obelisk just yet.")
    sm.setQuestEx(OBELISK_QUEST, "quest", "1")
elif sm.hasQuestCompleted(OBELISK_QUEST):
    # modernms: once the way underground is found, the Obelisk entrance leads to the Azwan Refuge Zone. Upstream's
    # script did nothing here, so leaving the Refuge Zone locked players out of it.
    sm.warp(AZWAN_REFUGE_ZONE, REFUGE_ZONE_LEFT_PORTAL)
else:
    sm.systemMessage("The entrance is blocked.")
sm.dispose()
