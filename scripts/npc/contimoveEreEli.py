# Kiriru (1100003), Sky Ferry (130000210): the ferry to the Six Path Crossway on Victoria Island
FEE = 100
SHIP = 200090031
STATION = 104020120
RIDE_SECONDS = 30
DISPATCH_LEVEL = 13

sm.sendNext("Would you like to leave #m130000000#? Then you came to the right place! This ship will take you to the #bSix Path Crossway#k on #bVictoria Island#k.")
if chr.getLevel() < DISPATCH_LEVEL:
    sm.sendSay("...Hmm, you're not Lv. 13 yet... Why don't you train a little more before you go? Victoria Island is a tough place. You should go after you reach Lv. 13 and receive the dispatch mission to Henesys. I mean, that's my advice. I can't STOP from going if you really want to...")
if sm.sendAskYesNo("It will take about #b30 seconds#k to get to the #bSix Path Crossway#k on Victoria Island. The fee is #b100#k Mesos. Are you ready to board?"):
    if sm.getMesos() < FEE:
        sm.sendSayOkay("You don't have enough Mesos.")
    else:
        sm.deductMesos(FEE)
        sm.warp(SHIP)
        sm.createClock(RIDE_SECONDS)
        sm.invokeAfterDelay(RIDE_SECONDS * 1000, "warp", STATION, 0)
sm.dispose()
