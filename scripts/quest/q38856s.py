# 38856 [Heliseum] Counterattack - start (Edea). Sends you to your own copy of the castle's 1st floor, 20 minutes for
# the three floors.
execfile("scripts/quest/_heliseum_nova.py")

FIRST_FLOOR = 993167640
CASTLE_SECONDS = 1200

if sm.hasQuest(parentID):
    if sm.sendAskYesNo("#b(Go back to the 1st floor of the Tyrant's Castle?)#k"):
        sm.warpInstanceIn(FIRST_FLOOR, 0)
        sm.setInstanceTime(CASTLE_SECONDS, DOWNTOWN_BLACK_MARKET)
else:
    edea("Hm. So Piston's been injured. That's not ideal, but not everything is doom and gloom.")
    edea("Long story short, after we got that info about Velderoth, we were able to figure out when the Specters are planning to attack.")
    you("#b...! ")
    edea("Of course we have no intention of sitting on our hands. Once Tiron returns from scouting, we'll launch our counterattack.")
    edea("If we're successful, we'll deal a serious blow to Magnus. But in order to do that, we'll need your help. Can I count on you?")
    if askEdea("Ready to go?"):
        sm.startQuest(parentID)
        sm.warpInstanceIn(FIRST_FLOOR, 0)
        sm.setInstanceTime(CASTLE_SECONDS, DOWNTOWN_BLACK_MARKET)
sm.dispose()
