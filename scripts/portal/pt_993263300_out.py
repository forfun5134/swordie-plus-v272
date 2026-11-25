# Luxe Sauna Room exit: back to the map the room was entered from (LuxeSauna writes the stay's result on the way).
from net.swordie.ms.client.character.events import LuxeSauna

if sm.sendAskYesNo("Do you want to leave here?"):
    LuxeSauna.leave(chr)
