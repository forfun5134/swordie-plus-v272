# 23120 Catching the Water Thief Monster - start
execfile("scripts/quest/_edelstein_resistance.py")
STROLLING_PATH_3 = 310030200

line(SURL, "#face0#I work all day and all night, just so I can make enough money to 'nap.' And the best way to make money is to acquire something that's abundant in one place and sell it somewhere it's rare!", True)
line(SURL, "#face0#That's why I sell a lot of water. You'd be surprised how many regions are suffering from drought.")
line(SURL, "#face0#But the water in my storage has been disappearing, little by little, sure as day! It's the #r#o2150000#s#k. I know it! They're snatching my water when I have my back turned.")
if accept(SURL, SURL, "#face0#How am I ever going to earn enough to 'nap' if I have nothing to sell? Help me!\r\n\r\n#b(* If you accept, you will move to #m310030200#.)"):
    begin(parentID)
    line(SURL, "#face0#There are many #r#o2150000#s#k in #b#m310030200##k! Eliminate them, gather #b#e10#n #t4000601##k items that they stole, and use them to fill my #bwater tank#k in the #bstorage room next to me#k! ", True, BOX)
    line(SURL, "#face0#Oh, remember one thing. When you fill the water tank, you must #bseparate the bottles and drop them one at a time#k. If you try to drop too many of them at once, you will fail. Don't forget that!", param=BOX)
    line(SURL, "#face0#I'll send you to #b#m310030200##k.", param=BOX)
    if sm.hasQuest(parentID):
        sm.warp(STROLLING_PATH_3)
sm.dispose()
