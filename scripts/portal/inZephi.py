# Portal script inZephi.
# Giant Tree (North Forest): Jeppi's Hideout, for The Kerning City Book Store Owner 2 (2631). The Dark Lord's
# minions are there too (field/q2631M). The Meeting with Jeppi (2632) is handed in to Jeppi there.
if sm.hasQuest(2631) or sm.hasQuest(2632):
    sm.warp(910100200, 3)
else:
    chr.chatMessage("A hollow in the giant tree. Nobody seems to be home.")
sm.dispose()
