# 38852 [Heliseum] Melancholy Victor - end (Edea)
execfile("scripts/quest/_heliseum_nova.py")

edea("Did you find the key? Huh? There were OTHER creations in the workshop? ...Show me what you've got there.")
edea("This... looks like #bVictor's journal#k. Let me see. ")
edea("...Now I think I know why Victor died so suddenly. ")
edea("Victor had a woman he loved, but she was sickly. Before they could get married, she passed away. Victor was heartbroken. He isolated himself and just painted all day long.")
edea("Then someone sent Victor a gift. A #rmagic canvas#k that could bring what was painted to life. Victor was overjoyed. He painted his bride-to-be over and over again, trying to bring her back.")
edea("But the paintings only came to life as dolls. He couldn't paint her realistically enough. No matter what he tried, he could capture her look, but not her spirit.")
edea("Every time he tried -- and he kept on trying -- the canvas #rtook a little bit of his own spirit away#k. Over time, he lost his sense of self, became a slave to his paintings. In the last journal entry, he... says his goodbyes before he ends it all.")
edea("...I never knew. I knew he was hurting, of course, but... *sigh* I think what you saw in the workshop was the part of Victor's spirit that the canvas absorbed.")
edea("Now I know what happened to both of them. And I wish I didn't.")
if askEdea("Let's continue at the Downtown Black Market.\n\n#e#r* You will move to the quest map automatically upon accepting.#k"):
    edea("I'll move you now.")
    if sm.completeQuest(parentID):
        sm.giveExp(3544527)
        sm.warp(DOWNTOWN_BLACK_MARKET)
sm.dispose()
