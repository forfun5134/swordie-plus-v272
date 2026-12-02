# Halloween Manor Blueprint: adds its Construction templates (8, 9, 10, by Etc/myHome.img category) to the [Home] Build list.
# Messages: String/myHome.img construction/AlreadyRegisteredItem and construction/MovedToInventory.
if sm.unlockHomeTemplates(8, 9, 10) > 0:
    sm.consumeItem(2631049)
    sm.chat("You unlocked the Halloween Manor Blueprint customization for use.")
else:
    sm.chat("You already own that building customization.")
sm.dispose()
