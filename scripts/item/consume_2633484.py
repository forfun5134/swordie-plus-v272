# Colonial-Style Home Expansion Blueprint: adds its Construction templates (21, 22, 23, by Etc/myHome.img category) to the [Home] Build list.
# Messages: String/myHome.img construction/AlreadyRegisteredItem and construction/MovedToInventory.
if sm.unlockHomeTemplates(21, 22, 23) > 0:
    sm.consumeItem(2633484)
    sm.chat("You unlocked the Colonial-Style Home Expansion Blueprint customization for use.")
else:
    sm.chat("You already own that building customization.")
sm.dispose()
