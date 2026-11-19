# Prototype Etherion (2832400): any number at once, one Etherion each into the Etherion record
ERION = 9063986
PROTOTYPE_ETHERION = 2832400
ETHERION_RECORD = 600552
NO_TEMPLATE = 0
INNER_SPEAKER = 3
INNER_PARAM = 4


def erion():
    sm.setSpeakerType(INNER_SPEAKER)
    sm.setSpeakerID(NO_TEMPLATE)
    sm.setParam(INNER_PARAM)
    sm.setInnerOverrideSpeakerTemplateID(ERION)


def record(key):
    # None when the record holds something that is not a count
    value = sm.getQuestEx(ETHERION_RECORD, key)
    if not value:
        return 0
    try:
        return int(value)
    except ValueError:
        return None


held = sm.getQuantityOfItem(PROTOTYPE_ETHERION)
erion()
count = sm.sendAskNumber("You have #b#i2832400:# #t2832400:##k x#b%d#k in your inventory.\r\n"
                         "How many do you want to use #b#eat once#n#k?\r\n\r\n"
                         "#r* The first #t2832400# in your inventory is used first, regardless of tradability." % held,
                         held, 1, held)
if not sm.sendAskYesNo("Do you really want to use #b#i2832400:# #t2832400:##k x#b%d#k?\r\n"
                       "You'll get #b#eEtherion x%d#n#k.\r\n\r\n"
                       "#r* The first #t2832400# in your inventory is used first, regardless of tradability." % (count, count)):
    sm.dispose()
etr = record("etr")
total = record("totalEtr")
if etr is None or total is None:
    sm.dispose()
used = sm.consumeItemWithoutEffect(PROTOTYPE_ETHERION, count)
if used == 0:
    sm.dispose()
sm.setQuestEx(ETHERION_RECORD, "etr", str(etr + used))
sm.setQuestEx(ETHERION_RECORD, "totalEtr", str(total + used))
sm.showQuestItemEffectAfterLine([[PROTOTYPE_ETHERION, -used]])
sm.sendNext("You got #b#i4037499:# #t4037499:##k x#e#b%d#n#k!" % used)
sm.dispose()
