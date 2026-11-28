# Luxe Sauna Room: the field's own window shows the time left (quest-ex 600190 bonusCoupon - bonusUsed, in 5-second
# ticks); the server runs the stay: an EXP tick every 5 seconds until the time runs out (LuxeSauna).
from net.swordie.ms.client.character.events import LuxeSauna

LuxeSauna.onRoomEnter(chr)
