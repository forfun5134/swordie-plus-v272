# Cozy Mushroom House Expansion Blueprint: adds its Construction templates (18, 19, 20, by Etc/myHome.img category) to the [Home] Build list.
# Messages: String/myHome.img construction/AlreadyRegisteredItem and construction/MovedToInventory.
if sm.unlockHomeTemplates(18, 19, 20) > 0:
    sm.consumeItem(2633483)
    sm.chat("You unlocked the Cozy Mushroom House Expansion Blueprint customization for use.")
else:
    sm.chat("You already own that building customization.")
sm.dispose()
