# Mysterious Star Speck Box (2830545): up to 100 at once, each Star Specks or a Shining Star Speck
import random

MAPLE_ADMINISTRATOR = 9010000
FABIAN = 9201664
STAR_SPECK_BOX = 2830545
STAR_SPECK = 4037446
SHINING_STAR_SPECK = 4037447
# (item, count, weight): no rates in the WZ; weights are the 68 logged GMS opens (plans/custom-overrides.md)
CONTENTS = [(STAR_SPECK, 1, 39), (STAR_SPECK, 2, 13), (STAR_SPECK, 3, 7), (SHINING_STAR_SPECK, 1, 9)]
MOST_AT_ONCE = 100
ADMIN_SPEAKER = 4
INNER_PARAM = 4


def roll():
    pick = random.randint(1, sum([weight for item, count, weight in CONTENTS]))
    for item, count, weight in CONTENTS:
        pick -= weight
        if pick <= 0:
            return item, count


sm.setSpeakerType(ADMIN_SPEAKER)
sm.setSpeakerID(MAPLE_ADMINISTRATOR)
sm.setParam(INNER_PARAM)
sm.setInnerOverrideSpeakerTemplateID(FABIAN)
held = sm.getQuantityOfItem(STAR_SPECK_BOX)
most = min(held, MOST_AT_ONCE)
count = sm.sendAskNumber("\r\nI see you've got a Mysterious Star Speck Box.\r\nYou can use up to #b100#k boxes at a time.\r\n\r\n"
                         "How many #i2830545:# #b#t2830545##k do you want to use? (Owned: #b%d#k)" % held, most, 1, most)
opened = [roll() for i in range(count)]
for item in (STAR_SPECK, SHINING_STAR_SPECK):
    if not sm.canHold(item, sum([n for got, n in opened if got == item])):
        sm.sendSayOkay("Please check if your inventory is full or not.")
        sm.dispose()
used = 0
for item, n in opened:
    if sm.consumeItemWithoutEffect(STAR_SPECK_BOX, 1) == 0:
        break
    used += 1
    sm.giveItemWithoutEffect(item, n, 0)
    sm.showQuestItemEffectAfterLine([[item, n], [STAR_SPECK_BOX, -1]])
if used == 0:
    sm.dispose()
sm.sendSayOkay("\r\nOpened #i2830545:# #b#t2830545##k #r#ex%d#k#n." % used)
sm.dispose()
