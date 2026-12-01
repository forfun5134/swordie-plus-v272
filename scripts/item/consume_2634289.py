# Eastern-Style Home Expansion Blueprint: adds its Construction templates (27, 28, by Etc/myHome.img category) to the
# [Home] Build list. Its v272 description says it starts an expansion quest instead, which isn't captured or built:
# the template unlock as the other expansion blueprints here. Messages: String/myHome.img construction/
# AlreadyRegisteredItem and construction/MovedToInventory.
if sm.unlockHomeTemplates(27, 28) > 0:
    sm.consumeItem(2634289)
    sm.chat("You unlocked the Eastern-Style Home Expansion Blueprint customization for use.")
else:
    sm.chat("You already own that building customization.")
sm.dispose()
