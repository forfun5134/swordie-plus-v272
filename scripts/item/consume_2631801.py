# Beach Townhouse Blueprint: adds its Construction templates (12, 13, 14, by Etc/myHome.img category) to the [Home] Build list.
# Messages: String/myHome.img construction/AlreadyRegisteredItem and construction/MovedToInventory.
if sm.unlockHomeTemplates(12, 13, 14) > 0:
    sm.consumeItem(2631801)
    sm.chat("You unlocked the Beach Townhouse Blueprint customization for use.")
else:
    sm.chat("You already own that building customization.")
sm.dispose()
