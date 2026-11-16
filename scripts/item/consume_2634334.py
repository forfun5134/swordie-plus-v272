# Power Elixir x100 Coupon (2634334)
POWER_ELIXIR = 2000019

if sm.canHold(POWER_ELIXIR):
    sm.consumeItem()
    sm.giveItem(POWER_ELIXIR, 100)
sm.dispose()
