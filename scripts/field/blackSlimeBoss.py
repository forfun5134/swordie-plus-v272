# id 120041900 (Gold Beach : Shady Beach), field 120041900
LAYER_KEY = "1"
ENTRANCE_ANIMATION = "Map/Effect.img/goldBeach/blackSlimeBoss"
ORIGIN_CENTER = 4

sm.lockInGameUI(True, False)
sm.blind(1, 255, 0, 0)
sm.onLayer(1200, LAYER_KEY, 0, 0, 0, ENTRANCE_ANIMATION, ORIGIN_CENTER, True, -1, False)
sm.sendDelay(4000)
sm.offLayer(500, LAYER_KEY, False)
sm.sendDelay(500)
sm.blind(0, 0, 0, 500)
sm.lockInGameUI(False, False)
sm.startQuest(26511)

# A Letter Across Ages (Shade 38040, record 38040 clear=clear): the message in a bottle is floated from this beach.
# The quest has no NPC to hand it in to.
if sm.hasQuest(38040) and sm.getQRValue(38040, "clear") != "clear":
    sm.setQRValue(38040, "clear", "clear")
    if sm.completeQuest(38040):
        sm.chatScript("You sent your message in a bottle to Freud. You feel a little better.")
