# Blueberry Farm Entry Pass (2832350): a new harvest open for 24 hours, then to the Blueberry Farm Entrance. The
# dialog, the record's keys and the order are GMS v272's (Hayato ToO Quests Boss Kai.txt 09:17:36).
from java.lang import System
from net.swordie.ms.client.character import BlueberryFarm

ASK = ("Would you like to go to the #b#eBlueberry Farm#k#n now?\n\n"
       "#r* You can get a large amount of EXP by harvesting all the Blueberries.\n"
       "* No EXP enhancing effects apply while on the Blueberry Farm.\n\n"
       "* It can be used for #eup to 24 hours#n.\n"
       "* Select the Blueberry Farm event from the Event List on the left of the screen to go to the "
       "#eBlueberry Farm Entrance#n.")
USED = "A Blueberry Farm Entry Pass has been used."

sm.setSpeakerType(3)
sm.setParam(4)
sm.setInnerOverrideSpeakerTemplateID(BlueberryFarm.MIHO)
now = System.currentTimeMillis()
refusal = BlueberryFarm.levelRefusal(chr.getLevel(), chr.getJob(), sm.hasQuestCompleted(BlueberryFarm.ZERO_STORY))
if refusal is not None:
    sm.sendSayOkay(refusal)
elif sm.getFieldID() == BlueberryFarm.FARM:
    sm.dispose()
elif BlueberryFarm.passInUse(chr, now):
    # no second pass while one is open (no GMS log of this case: nothing is said)
    sm.dispose()
elif sm.sendAskYesNo(ASK):
    BlueberryFarm.openPass(chr, now)
    sm.consumeItem()
    sm.systemMessage(USED)
    BlueberryFarm.setReturnMap(chr)
    sm.warp(BlueberryFarm.ENTRANCE, 0)
