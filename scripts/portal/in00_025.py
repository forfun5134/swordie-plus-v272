# Hieizan Temple story (Investigating Hieizan; two quest lines that mirror each other, 58918-58927 and 58928-58940).
# Inside West Tower Central Shrine 1 (811000026) is not in the v272 data, so the portal leads nowhere.
if sm.hasQuestCompleted(58925) or sm.hasQuestCompleted(58938):
    pass
else:
    chr.chatMessage("Mikagami won't let anyone into the shrine.")
sm.dispose()
