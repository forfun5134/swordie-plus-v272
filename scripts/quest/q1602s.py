# [Silent Crusade] The Mysterious Woman - start
execfile("scripts/quest/_silent_crusade.py")

say(STARLING, "Say...haven't we met somewhere before? You seem familiar...")
if 1400 <= chr.getJob() <= 1412:
    you(STARLING, "#bI don't think so... Hey, what about your leg?! Wasn't it hurt a second ago?")
else:
    you(STARLING, "#bI don't think so... What about your leg? Wasn't it hurt a second ago?")
say(STARLING, "Huh? Oh, it's...it's a miracle! Anyway, would you mind doing me one more favor?")
you(STARLING, "#bUm...okay?")
if ask(STARLING, "Could you find my bag?"):
    say(STARLING, "A red monster carrying a guitar stole my bag while I was chasing after those guys. Hunt it down and get my bag back for me. I saw the fiend go into that strange portal on the #rEmpty Platform#k.")
    sm.startQuest(parentID)
sm.dispose()
