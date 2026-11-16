# 503281 [Legion] Weekly Dragon Extermination - start
# the quest record carries the kill counts, so no start date goes into it
execfile("scripts/quest/_legion_dame.py")

line("Hey!\r\nHow's your #bLegion#k?\r\nWatching your Legion grow in strength fills me with pride.", True)
if ask("If you defeat #b100 of the Dragon Whelps#k protecting the #rHuge Dragon#k, and #r20 Golden Wyverns#k, I will give you #b#i4310229:##t4310229# x200#k as a reward.\r\nWhat do you say?\r\n\r\n#r*This quest can be completed once per week,\r\nand resets after #e#rmidnight every Wednesday#n.#k"):
    sm.startQuest(parentID)
    closing("Ah, you enjoy a challenge, as expected!\r\nYou can hunt the #rDragon Whelps#k and #rGolden Wyverns#k in the #rDragon's Domain#k, reached by starting a #bLegion Raid#k. Come see me in town when you've completed your weekly quests.\r\nGood luck! ")
else:
    line("Come and see me whenever you are ready for the #b[Legion] Weekly Dragon Extermination#k.", True)
sm.dispose()
