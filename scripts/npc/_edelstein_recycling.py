# The children near Checky each trade a different item for Brighton's battery.
RECYCLING_QUEST = 23914
BATTERY = 4032750


def offer_battery_trade(sm, trade_item, trade_name):
    if not sm.hasQuest(RECYCLING_QUEST) or sm.hasItem(BATTERY):
        return False

    if not sm.hasItem(trade_item):
        sm.chat("Bring one %s to trade for a battery." % trade_name)
    elif sm.sendNext("#L0#Trade #z%d# for #z%d#.#l" % (trade_item, BATTERY)) == 0:
        if sm.hasQuest(RECYCLING_QUEST) and not sm.hasItem(BATTERY) and sm.hasItem(trade_item):
            if sm.canHold(BATTERY, 1):
                sm.consumeItem(trade_item)
                sm.giveItem(BATTERY)
            else:
                sm.chat("Make room in your Etc inventory.")
    return True
