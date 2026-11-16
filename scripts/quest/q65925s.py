# 65925 View from Above: Mo Xuan heads to the overlook
execfile("scripts/quest/_moxuan_story.py")
line(MO_XUAN, "#face1#(Haha. She's always trying her hardest.)", True, param=BOX_CLOSEABLE)
line(MO_XUAN, "#face1#(Oh, what if I surprised her by tagging along for her mission tomorrow?)", param=BOX_CLOSEABLE)
line(MO_XUAN, "#face1#(She's going to be so surprised. Well, better get to training myself so I can keep living up to her expectations.)", param=BOX_CLOSEABLE)
line(MO_XUAN, "#face1#(Let's see... It's a little crowded here. The overlook should be free this time of day.)", param=BOX_CLOSEABLE)
sm.startQuest(parentID)
sm.dispose()
