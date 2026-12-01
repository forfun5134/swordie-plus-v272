# 1560 [Lion King's Castle] The True Curse - start
execfile("scripts/quest/_lion_castle.py")

SECRET_CORRIDOR = 921140000

line(IFIA, "If he refuses to accept any evidence you present, I'll confront him directly. I couldn't go before due to the monsters, but I can now if you're willing to help me. Please, come with me to the Audience Room. Can I count on you? ", True)
if sm.sendAskAccept2("Please, come with me to the Audience Room. Help me meet Leon! \r\n\r\n#b#e(If you accept, you will automatically move to the Secret Corridor.)#n#k"):
    sm.startQuest(parentID)
    if sm.hasQuest(parentID):
        sm.setNextInstanceProperty("ifiaTrueCurse", True)
        sm.warpInstanceIn(SECRET_CORRIDOR, 0)
sm.dispose()
