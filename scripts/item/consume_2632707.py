# Forest Two-Story Maplemas Cabin Blueprint: adds its Construction templates (15, 16, 17, by Etc/myHome.img category) to the [Home] Build list.
# Messages: String/myHome.img construction/AlreadyRegisteredItem and construction/MovedToInventory.
if sm.unlockHomeTemplates(15, 16, 17) > 0:
    sm.consumeItem(2632707)
    sm.chat("You unlocked the Forest Two-Story Maplemas Cabin Blueprint customization for use.")
else:
    sm.chat("You already own that building customization.")
sm.dispose()
