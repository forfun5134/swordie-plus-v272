# 500763 [Home] A Place of Your Own (Lv. 200, start): the flyer. From a GMS packet capture (2026-11-21, Sena):
# every sound, dim, layer, delay and line below is as GMS sent it. Accepting keeps where you were (64590 record rMap,
# as GMS) and moves you to Mushroom Park (871000010), where Amy sells the house (field/enter_871000010).
TUTORIAL = 500763
PLACE_OF_YOUR_OWN = 64590
MUSHROOM_PARK = 871000010
FLYER_FLYING = "Effect/DirectionWz2.img/effect/myHome/4"
FLYER = "Effect/DirectionWz2.img/effect/myHome/3"

# Dialogue exactly as GMS sends it (packet capture 2026-11-21): NPC lines are box chat with param 0x25 (not
# cancellable, override speaker, box chat) and the portrait NPC as the inner speaker; the player's lines are param
# 0x39 (not cancellable, flipped, player as speaker, box chat). The texts carry GMS's own #face# and #b codes.
def npc_line(portrait, text):
    sm.resetParam()
    sm.setBoxChat()
    sm.setParam(0x25)
    sm.setInnerOverrideSpeakerTemplateID(portrait)
    return sm.sendNext(text)

def me(text):
    sm.resetParam()
    sm.setBoxChat()
    sm.setParam(0x39)
    return sm.sendNext(text)

sm.lockInGameUI(True, False)
sm.playSound("Sound/PL_Sound.img/myHome/flyingPaper", 128)
sm.blind(1, 150, 0, 300)
sm.sendDelay(300)
sm.onLayer(150, "0", 200, -500, 12, FLYER_FLYING, 4, False, -1, False)
sm.moveLayer(600, "0", -200, 400)
sm.sendDelay(600)
sm.moveLayer(450, "0", 150, 300)
sm.sendDelay(300)
sm.offLayer(600, "0", False)
sm.sendDelay(300)
me("#bUgh, that scared me! What is this?")
sm.onLayer(500, "1", 0, 100, 12, FLYER, 7, False, -1, False)
sm.sendDelay(1000)
sm.moveLayer(1000, "1", 0, -200)
sm.sendDelay(1500)
me("#b...Selling Henesys Mushroom House? ")
sm.moveLayer(1000, "1", 0, -300)
sm.sendDelay(2000)
me("#bOnly 500,000 mesos?!")
sm.sendDelay(300)
sm.cameraSwitch(19, 0)  # GMS 272.3 (packet capture): the camera back as the flyer leaves
sm.offLayer(1000, "1", False)
sm.blind(0, 0, 0, 1000)
sm.directionSceneEnd(700)
sm.lockInGameUI(False)
sm.resetParam()
sm.setBoxChat()
sm.setParam(0x39)
answer = sm.sendNext("#bI can't believe this... Will I finally have a home in Maple World?\r\n"
                     "#L0# Pinch me, I'm dreaming! And if I'm not, let's sign that contract!#l\r\n"
                     "#L1# Who has time for real estate? I'll think about it later.#l\r\n"
                     "#r* The [Home] tutorial quest can only be completed once per account per world, and upon "
                     "completion of the tutorial, all your characters on that world can access the [Home] system. "
                     "You cannot change the character you are using for the quest while it is in progress, so "
                     "choose carefully!\r\n"
                     "#k* If you accept, you will automatically move to the relevant spot right away.")
if answer == 0:
    sm.startQuestNoCheck(TUTORIAL)
    sm.startQuestNoCheck(PLACE_OF_YOUR_OWN)
    sm.setQRValue(PLACE_OF_YOUR_OWN, "rMap", str(sm.getFieldID()))
    sm.warp(MUSHROOM_PARK, 0)
sm.dispose()
