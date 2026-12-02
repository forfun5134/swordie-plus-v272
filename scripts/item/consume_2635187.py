# Halloween Manor Expansion Blueprint: adds its Construction templates (29, 30, 31, by Etc/myHome.img category) to the [Home] Build list.
# Messages: String/myHome.img construction/AlreadyRegisteredItem and construction/MovedToInventory.
if sm.unlockHomeTemplates(29, 30, 31) > 0:
    sm.consumeItem(2635187)
    sm.chat("You unlocked the Halloween Manor Expansion Blueprint customization for use.")
else:
    sm.chat("You already own that building customization.")
sm.dispose()
