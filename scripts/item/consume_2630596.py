# Cozy Mushroom House Blueprints: adds its Construction templates (2, 3, 4, by Etc/myHome.img category) to the [Home] Build list.
# Messages: String/myHome.img construction/AlreadyRegisteredItem and construction/MovedToInventory.
# It can't be dropped, and the tutorial's Cozy Mushroom House Blueprint (2630598) already gives these plans, so it's
# used up either way (one handed out by [Home] Jeffrey's Gift before that quest stopped giving it).
if sm.unlockHomeTemplates(2, 3, 4) > 0:
    sm.chat("You unlocked the Cozy Mushroom House Blueprints customization for use.")
else:
    sm.chat("You already own that building customization.")
sm.consumeItem(2630596)
sm.dispose()
