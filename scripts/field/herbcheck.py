# herbcheck: 811000006 Hidden Field of Momijigaoka 3 (Map.wz onUserEnter; the other hidden fields have none).
# [Princess No] Takeda Shingen's Request 2 (58903): with 3 Contaminated Goblin Detritus (4009286) the herb sprout
# (9130117) grows and gives the Herb (4034128); record 58903 chk=1. As GMS 272.3 plays it (packet capture
# Princess-No-01, 2026-11-28): the thought, the scene (the sprout spawned, scattered, "grow", harvested), the items
# swapped (all the detritus held is taken: 7 in the capture), "You got the herb." and the map entered again. Without
# 3 of them (and on that re-entry), the chat line GMS sends.
from net.swordie.ms.connection.packet import NpcPool

REQUEST_2 = 58903
DETRITUS = 4009286
HERB = 4034128
SPROUT = 9130117
FIELD = 811000006
NEEDED = 3


def thought(text):
    sm.setSpeakerType(3)
    sm.setParam(0x39)
    sm.setColor(1)
    return sm.sendNext(text)


if sm.hasQuest(REQUEST_2):
    if sm.getQRValue(REQUEST_2, "chk") != "1" and sm.hasItem(DETRITUS, NEEDED):
        thought("(As you approached the #p9130117##, a pungent aroma tickled at your senses. It seems that this is "
                "the #b#p9130117##k that #b#p9401180##k was talking about.)")
        sm.lockInGameUI(True, False)
        sm.blind(True, 255, 0, 0, 0, 0)
        sm.teleportInScene(85, -630)
        sprout = sm.sendNpcController(SPROUT, -46, -630)
        sm.showNpcSpecialActionByObjectId(sprout, "summon", 0)
        sm.sendDelay(1200)
        thought("(You scattered #b#t4009286##k on #b#p9130117##k.)")
        sm.sendDelay(1200)
        sm.blind(False, 0, 0, 0, 0, 1000)
        sm.sendDelay(1400)
        sm.zoomCamera(1000, 1500, 1000, 55, -628)
        sm.sendDelay(1500)
        sm.getChr().write(NpcPool.npcSetSpecialAction(sprout, "grow", 1, True))
        sm.sendDelay(5000)
        sm.setSpeakerType(3)
        sm.setParam(0x38)
        sm.setColor(1)
        sm.sendNext("(Harvested the #b#i4034128# #t4034128##k!)")
        sm.setNpcAlphaByObjectId(sprout, 0, 100)
        sm.sendDelay(500)
        sm.sendNpcController(sprout, False)
        sm.sendDelay(1500)
        sm.lockInGameUI(False, True)
        sm.setQRValue(REQUEST_2, "chk", "1")
        sm.consumeItem(DETRITUS, sm.getQuantityOfItem(DETRITUS))
        sm.giveItem(HERB)
        sm.systemMessage("You got the herb.")
        sm.warp(FIELD, 0)
    else:
        sm.systemMessage("You do not have enough Contaminated Goblin Detritus.")
sm.dispose()
