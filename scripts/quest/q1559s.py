# 1559 [Lion King's Castle] The Deluded King - start
execfile("scripts/quest/_lion_castle.py")

AUDIENCE_ROOM_2 = 921140004

line(IFIA, "I found the Flower Book from my memories with Leon in the rose garden. Neither of us was talented enough to make it pretty, but we had fun making it. Please give this to Leon.", True)
start_and_move(IFIA, "If you were to take the #t4032837# to Leon, maybe he would realize that I wait here for him. Please, I know it's unlikely, but you must try. Take the book to the #bAudience Room#k... \r\n\r\n#b#e(If you accept, you will automatically move to the Audience Room.)#n#k", parentID, AUDIENCE_ROOM_2)
sm.dispose()
