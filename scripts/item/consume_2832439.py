# Sol Erda/Sol Erda Fragment Selector Coupon (2832439): Sol Erda x1 (7 days) or Sol Erda Fragment x30 per coupon
MAPLE_ADMINISTRATOR = 9010000
SELECTOR = 2832439
CHOICES = {1: (2637338, 1, 7), 2: (4009548, 30, 0)}
MOST_AT_ONCE = 300
CLAIM = "Claim"
NO_TEMPLATE = 0
ADMIN_SPEAKER = 4
INNER_SPEAKER = 3
INNER_PARAM = 4
NOT_CANCELLABLE = 1


def admin(param):
    sm.setSpeakerType(ADMIN_SPEAKER)
    sm.setSpeakerID(MAPLE_ADMINISTRATOR)
    sm.setParam(param)


def inner(param):
    sm.setSpeakerType(INNER_SPEAKER)
    sm.setSpeakerID(NO_TEMPLATE)
    sm.setParam(param)
    sm.setInnerOverrideSpeakerTemplateID(MAPLE_ADMINISTRATOR)


held = sm.getQuantityOfItem(SELECTOR)
admin(0)
choice = sm.sendNext("Please select the item you'd like.\r\n\r\nOwned #b#t2832439:##k: #rx#e%d#k#n\r\n\r\n"
                     "#L1# #b#i2637338:# #t2637338# (x1 per selector coupon)#l\r\n"
                     "#L2# #b#i4009548:# #t4009548# (x30 per selector coupon)#l" % held)
if choice not in CHOICES:
    sm.dispose()
item, per, days = CHOICES[choice]
most = min(held, MOST_AT_ONCE)
inner(INNER_PARAM)
count = sm.sendAskNumber("\r\nOwned #b#t2832439:##k: #rx#e%d#k#n\r\n\r\n"
                         "Exchange #b#e#i%d:# #t%d:##r x%d#k#n\r\nfor #r1#k #b#e#i2832439:# #t2832439:##k.#n\r\n\r\n"
                         "#eEnter the amount of #b#t2832439:#s#k you want to use.\r\n\r\n"
                         "#r#n* Selector coupons are used starting from the top of your inventory.\r\n"
                         "* You can exchange up to 300 at once." % (held, item, item, per), most, 1, most)
total = count * per
typed = sm.sendAskText("If you're sure you want #r#fs18##i%d:# #t%d:# x%d#fs12##k,\r\nenter #eClaim#n in the box\r\n below.\r\n\r\n"
                       "#r#fs18##e(Example) Claim#n#fs12##k\r\n\r\n"
                       "#b#fs18##e<Current Character> Lv. %d #h0# #n#fs12##k" % (item, item, total, sm.getChr().getLevel()),
                       "", 1, 30)
if typed != CLAIM:
    inner(INNER_PARAM | NOT_CANCELLABLE)
    sm.sendSayOkay("\r\nYou need to enter it correctly to receive the item.")
    sm.dispose()
if not sm.canHold(item, total):
    inner(INNER_PARAM)
    sm.sendSayOkay("Please check if your inventory is full or not.")
    sm.dispose()
used = sm.consumeItemWithoutEffect(SELECTOR, count)
if used == 0:
    sm.dispose()
total = used * per
sm.giveItemWithoutEffect(item, total, days)
sm.showQuestItemEffectAfterLine([[SELECTOR, -used], [item, total]])
admin(0)
sm.sendNext("\r\nI've given you #b#t%d:# x%d#k! \r\n\r\n\r\n#fUI/UIWindow2.img/QuestIcon/4/0##b#e\r\n#i%d:# #t%d:# x%d#n#k"
            % (item, total, item, item, total))
sm.dispose()
