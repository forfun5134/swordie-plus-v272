# Test helper (!script npc homeShoppingFinishNow): ends the running shopping trip now, so collecting it can be tried
# without waiting out the hours. Not a GMS feature.
from net.swordie.ms.client.character.home import Home
import time

if sm.getQRValue(Home.SHOPPING_RECORD, "t"):
    sm.setQRValue(Home.SHOPPING_RECORD, "t", Home.recordTime(long(time.time() * 1000) - 60000))
    sm.chat("Shopping trip ended. Open the Shopping tab to collect it.")
else:
    sm.chat("No shopping trip is running.")
sm.dispose()
