# Beach Townhouse Expansion Blueprint: adds its Construction templates (24, 25, 26, by Etc/myHome.img category) to the [Home] Build list.
# Messages: String/myHome.img construction/AlreadyRegisteredItem and construction/MovedToInventory.
if sm.unlockHomeTemplates(24, 25, 26) > 0:
    sm.consumeItem(2633485)
    sm.chat("You unlocked the Beach Townhouse Expansion Blueprint customization for use.")
else:
    sm.chat("You already own that building customization.")
sm.dispose()
