# 23021 After School Special Training - end
execfile("scripts/quest/_edelstein_resistance.py")

line(BELLE, "#face0#Ah, you're here. It's been a while since we've met up here. You have no idea how FRUSTRATING it is to pretend to be a weak, fragile woman.", True)
if confirm(BELLE, BELLE_RESISTANCE, "#face0#Anyway, I've got a mission for you. I picked a tough one. You're in, right?"):
    line(BELLE, "#face0#Of course you agree! Wild Hunters fear nothing! Talk to me again to get details about the mission, hm?", True)
    sm.completeQuest(parentID)
sm.dispose()
