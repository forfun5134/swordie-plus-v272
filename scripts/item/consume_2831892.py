# Maple Academy Blueprint: adds its Construction templates (47, 48, 49, by Etc/myHome.img category) to the [Home] Build list.
# Messages: String/myHome.img construction/AlreadyRegisteredItem and construction/MovedToInventory.
if sm.unlockHomeTemplates(47, 48, 49) > 0:
    sm.consumeItem(2831892)
    sm.chat("You unlocked the Maple Academy Blueprint customization for use.")
else:
    sm.chat("You already own that building customization.")
sm.dispose()
