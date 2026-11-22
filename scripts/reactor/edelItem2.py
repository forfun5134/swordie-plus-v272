# Whipped Cream Machine (3102002), Ulrika's Hideout (931010020)
# 'Big Sister's Birthday Party 1' (23928): hit the machine to get the Fluffy Whipped Cream. It has four hit states, so
# the cream comes out on the fourth hit, and only while the quest still needs it.
BIG_SISTERS_BIRTHDAY_PARTY_1 = 23928
FLUFFY_WHIPPED_CREAM = 4032760

reactor.incHitCount()
if reactor.getHitCount() >= 4:
    if sm.hasQuest(BIG_SISTERS_BIRTHDAY_PARTY_1) and not sm.hasItem(FLUFFY_WHIPPED_CREAM):
        sm.dropItem(FLUFFY_WHIPPED_CREAM, sm.getPosition(objectID).getX(), sm.getPosition(objectID).getY())
    sm.removeReactor()
sm.dispose()
