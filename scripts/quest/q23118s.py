# 23118 Request of the Test Subject 2 - start
execfile("scripts/quest/_edelstein_resistance.py")

line(VITA, "#face10#The medicine is ready! I THINK it should give a temporary boost to your Attack Power and Defense, but there might be some side effects...", True)
line(0, "Guess you better inject the medicine into me so we can find out.", param=BOX_THOUGHT)
if accept(VITA, VITA_RESISTANCE, "#face10#What? You?! You're going to take the medicine yourself? But it could be dangerous, and... Are you sure you want to do this? Do you really trust me that much?"):
    line(VITA, "#face13##b(Tears form in the corners of Vita's eyes.)#k\r\nI didn't realize you believed in me that much. I know, it's silly to cry, but you've given me confidence. Okay, I'm going to inject the medicine into your arm. Tell me if you start to feel funny.", True, BOX)
    line(VITA, "#face10#I've heard that there's a strong thing called the #r#o9300413##k in #b#m310010500##k. If you can defeat it, that'll prove that the medicine is good!", param=BOX)
    line(VITA, "#face10#Please #bdefeat the #o9300413# while you have the buff#k from my shot, then report the results to #p2151003##k.", param=BOX)
    line(VITA, "#face16#Thank you so much for trusting me. If it wasn't for you, I don't know where I'd be.", param=BOX)
    begin(parentID)
sm.dispose()
