# Portal script inZephi.
# Giant Tree (North Forest): Jeppi's Hideout, for The Kerning City Book Store Owner 2 (2631). The Dark Lord's
# minions are there too (field/q2631M). Also for The Meeting with Jeppi (2632, 2026-11-18): it's handed in to Jeppi
# there, and only 2631 let the player in, so 2632 could never be finished.
if sm.hasQuest(2631) or sm.hasQuest(2632):
    sm.warp(910100200, 3)
else:
    chr.chatMessage("A hollow in the giant tree. Nobody seems to be home.")
sm.dispose()
