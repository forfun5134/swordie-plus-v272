# [Ramuramu] Dawn Guardian Angel Ring (36019), end - Chief Slime hands over the Guardian Angel Ring Set Conversion
# Scroll (2539000, "You obtained a scroll from Chief Slime"). Quest.wz Act gives nothing, so the scroll comes from here.
SCROLL = 2539000

if sm.hasQuest(parentID):
    if sm.hasItem(SCROLL) or sm.canHold(SCROLL, 1):
        if not sm.hasItem(SCROLL):
            sm.giveItem(SCROLL)
        sm.completeQuest(parentID)
    else:
        sm.sendSayOkay("Please make room in your Use inventory first.")
sm.dispose()
