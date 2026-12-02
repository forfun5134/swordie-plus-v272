# Start Shopping in the Home window (controller RPC 56 with the pack key, Home.startShopping): the caretaker offers to
# go, as GMS 272.3 does (GMS 272.3-01; docs/home-shopping.md).
# Record 500778: bonusCoin, lotteryName, last (start), reward (rolled at the start), t (end); times yy/MM/dd/HH/mm on
# the client's clock (Home.recordTime).
import random
import time
from net.swordie.ms.constants import ServerFeatures
from net.swordie.ms.client.character.home import Home, HomeShopping

SHOPPING = 500778
# The world's home_shopping_time setting: the trip's length in percent of GMS's (100 = GMS's hours)
TIME_PERCENT = ServerFeatures.forCharacter(chr).getInt(ServerFeatures.Feature.HOME_SHOPPING_TIME)
# only Home.startShopping starts this, with the pack key; started bare it just closes
try:
    lotteryName
except NameError:
    lotteryName = None
manager = Home.caretakerOf(chr)
pack = HomeShopping.pack(lotteryName)
# The caretaker's Shopping (s3) shortens the trip. GMS 272.3: Amy at Shopping 10, 4 minutes off the 6-hour
# Small pack and 6 off the 9-hour Large pack; Amy at 12, 6 off the Large pack; Alvin at 9, none (and no bonus text).
# So 2 minutes per 3 hours from Shopping 10 (inferred; what Shopping 20 and up gives isn't known: taken as one more
# step per 10).
shopping_stat = int(sm.getQRValue(Home.caretakerStatsRecord(manager), "s3") or "0")
bonus = (pack.minutes() // 60) * 2 * (shopping_stat // 10) // 3 if pack is not None else 0


def caretaker_box(msg_param):
    sm.resetParam()
    sm.setSpeakerID(0)
    sm.setParam(msg_param)
    sm.setSpeakerType(3)
    sm.setColor(1)
    sm.setInnerOverrideSpeakerTemplateID(manager)


# Packs the [Home] episodes unlock (community guide: Ep 2 the Period catalog, Ep 3 the Townhouse one): the episode
# quest, GMS's name for the episode, its number and the episode and customization count before it (Quest.wz Check).
# GMS 272.3 still lists a locked pack and the caretaker refuses it when picked (GMS run gms33, Small
# Townhouse): the Townhouse line is as GMS sends them. Period's isn't known: the same line with Episode 2's quest and
# prerequisites, its episode name taken as the quest's (GMS calls Episode 3 'Amy's Cafe', so it may differ).
LOCKS = {
    "Antique": (500765, "Episode 2: The Postcard", 2, 1, 15),
    "LithCafe": (501024, "Episode 3: Amy's Cafe", 3, 2, 25),
}
lock = LOCKS.get(pack.category()) if pack is not None else None

if lock is not None and manager != 0 and not sm.hasQuestCompleted(lock[0]):
    housing = int(sm.getQRValue(Home.COUNT_RECORD, "housing") or "0")
    caretaker_box(0x24)
    sm.sendSay("#face0#You can't purchase this furnishing pack yet, sorry. Why not select another pack? "
               "\r\n\r\n#b * You must complete the quest '%s' in order to purchase this.\r\n * Episode %d "
               "Prerequisites: Complete Episode %d and collect at least %d customizations #r(%d/%d)"
               % (lock[1], lock[2], lock[3], lock[4], housing, lock[4]))
elif pack is not None and manager != 0:
    caretaker_box(0x24)
    extra = " #r(%dminute(s) additional reduction bonus)#k" % bonus if bonus > 0 else ""
    if sm.sendAskAccept2("#face0#Shopping for the #b%s#k will take #b%d hour(s)#k%s. Should I head out now?"
                         % (pack.name(), pack.minutes() // 60, extra)):
        now = time.time() * 1000
        stamp = lambda t: Home.recordTime(long(t))
        minutes = pack.minutes() - bonus
        if TIME_PERCENT == 0:
            end = now // 60000 * 60000  # the setting at 0 (not GMS): over at once
        elif TIME_PERCENT < 100:
            # the setting (not GMS): the records keep whole minutes, so a shortened trip ends on the next whole minute
            end = now + minutes * 60000.0 * TIME_PERCENT / 100
            end = (long(end) + 59999) // 60000 * 60000
        else:
            end = now + minutes * 60000
        # one item of the pack at random (GMS rolls it at the start; its odds aren't known)
        reward = random.choice(list(pack.items()))
        Home.beginShoppingTrip(chr, lotteryName, reward, stamp(now), stamp(end))
        caretaker_box(0x25)
        sm.sendNext("#face1#Okay! I'll pick out some nice furnishings, just you wait!")
        item, count = Home.shoppingReward(chr)
        if TIME_PERCENT == 0 and Home.shoppingFinished(chr) and sm.canHold(item, count):
            # instant trips: the hand-over as GMS does it for a finished trip (homeShoppingCollect.py); with no room
            # it waits for the next Shopping click
            sm.giveItem(item, count)
            Home.closeShoppingTrip(chr)
            caretaker_box(0x24)
            sm.sendSay("#face1#Look, I bought this #b#i%d,Count:%d:# #t%d,Count:%d##k!" % (item, count, item, count))
sm.dispose()
