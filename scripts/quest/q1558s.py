# 1558 [Lion King's Castle] The Mistrustful King - start
execfile("scripts/quest/_lion_castle.py")

AUDIENCE_ROOM_1 = 921140003

line(IFIA, "Oh, I'm sorry. I should have introduced myself. My name is #bIfia, the wife of Von Leon the Lion King#k. That would make me the Queen...if he still remembers me... Oh, has Luden sent you?", True)
line(IFIA, "To think that brave Luden also remains here as a ghost... It's oddly comforting, in its bittersweet way. I thought I was alone.")
line(IFIA, "For hundreds of years, I have watched this castle crumble, stone by stone. Can you imagine? Once, it was a place of beauty and glory. The sight of it would always warm my heart...")
line(IFIA, "And the same goes for the king, Leon... He was a master swordsman, but his strength of arms was tempered by #bthe warmth of his heart#k. His words were few, yet his works of kindness spoke for him. How could he have changed so...?")
line(IFIA, "What has the Black Mage done to him? What happened to the gentle man I once knew? Has he... #rcompletely forgotten about me#k? I don't know. Luden may believe that Leon will listen to me, but... Leon won't even respond to my voice.")
start_and_move(IFIA, "Please, would you meet with Leon on my behalf? He's not answering my voice, but I'm certain that he's in the #bAudience Room#k. Please find out whether #bLeon#k remembers me or not, and if he does, why he isn't answering me.\r\n\r\n#b#e(If you accept, you will automatically move to the Audience Room.)#n#k", parentID, AUDIENCE_ROOM_1)
sm.dispose()
