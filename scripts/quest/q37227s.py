execfile("scripts/quest/_lethe_story.py")

say(EXPLORER, "#face0#Hey there. Are you here to challenge the spirit of the tower too? You look strong enough for it.", first=True)
say(EXPLORER, "#face0#You can find him on one of the lowest floors of Orbis Tower. To be honest, given how strong the monsters there are, even getting to him is a challenge in itself.")
if not ask(EXPLORER_NPC, EXPLORER, "#face0#That said... If you're thinking about taking the spirit on, I can show you the way. I've been gearing up to challenge him myself.\r\n\r\n#b(* Accept to move to Orbis Tower.)"):
    sm.dispose()
sm.warp(993299707)
sm.dispose()
