# 23125 Delivering the Test Subject's Medicine - end
execfile("scripts/quest/_edelstein_resistance.py")

if "NpcSpeech=21592001" not in (sm.getQRValue(parentID) or ""):
    # the talk with J (q23125npctalk1) is the quest's delivery; the server doesn't count it as a hand-in requirement
    sm.dispose()
line(CLAUDINE, "#face8#Did you deliver the supplies? See a familiar face?", True)
line(CLAUDINE, "#face8#J seemed curious about you, so I thought I'd have you handle the supply run and take out two birds with one stone.")
finish(parentID)
line(CLAUDINE, "#face8#If you continue improving at this rate, you'll be going on missions with J before too long. I can't wait to see it.", True)
sm.dispose()
