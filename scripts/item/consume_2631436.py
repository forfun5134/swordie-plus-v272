# Eastern-Style Home Blueprint: adds its Construction templates (11, by Etc/myHome.img category) to the [Home] Build list.
# Messages: String/myHome.img construction/AlreadyRegisteredItem and construction/MovedToInventory.
if sm.unlockHomeTemplates(11) > 0:
    sm.consumeItem(2631436)
    sm.chat("You unlocked the Eastern-Style Home Blueprint customization for use.")
else:
    sm.chat("You already own that building customization.")
sm.dispose()
