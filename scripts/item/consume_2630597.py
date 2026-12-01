# Colonial-Style Home Blueprint: adds its Construction templates (5, 6, 7, by Etc/myHome.img category) to the [Home] Build list.
# Messages: String/myHome.img construction/AlreadyRegisteredItem and construction/MovedToInventory.
if sm.unlockHomeTemplates(5, 6, 7) > 0:
    sm.consumeItem(2630597)
    sm.chat("You unlocked the Colonial-Style Home Blueprint customization for use.")
else:
    sm.chat("You already own that building customization.")
sm.dispose()
