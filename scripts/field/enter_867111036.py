# ISS Pillager (867111036) - The Tiger and the Dragon (59734): find Lingling through the trap corridor, meet her, and
# subdue her when she goes berserk. Lines as in the GMS playthrough (Jaqdaw, "Stellar Detective 6", gauntlet 2:31 to
# 3:36, reunion 3:47 to 4:36, fight 4:36 to 5:00). Ends by starting An Undying Bond (59735) in 867111037.
# Simplified: the timed trap gauntlet is a handful of Lingling Clones and Infiltrators to defeat, and the fight is
# one Alpha Lingling to defeat. The full-screen black-panther art of 3:36 is not played.
# TODO unread line at 4:36: Hayato's line before the fight starts (begins "Someth...", cut off in every frame).
# TODO order of 4:01 to 4:13 read from the OCR and frames together; Chase's "No way" at 4:07 has no frame showing it.
execfile("scripts/quest/_stellar.py")

TIGER_AND_DRAGON = 59734
UNDYING_BOND = 59735
LINGLING = 9400038
LINGLING_CLONE = 9410853
LINGLING_INFILTRATOR = 9410854
ALPHA_LINGLING = 9410855
FLOOR = 126


def clearMobs():
    while sm.hasMobsInField():
        sm.waitForMobDeath()


if not sm.hasQuest(TIGER_AND_DRAGON):
    stranded()

# the trap gauntlet, simplified to the monsters found along it
sm.teleportInField(450, FLOOR)
sm.chatScript("Make it past the traps and find Lingling!")
for x in (750, 900, 1050):
    sm.spawnMob(LINGLING_CLONE, x, FLOOR, False)
for x in (1200, 1350, 1500):
    sm.spawnMob(LINGLING_INFILTRATOR, x, FLOOR, False)
clearMobs()

# Lingling and the detectives
openScene()
sm.teleportInField(860, FLOOR)
sm.blind(True, 255, 0, 0, 0, 0)
jett = actor(JETT, 600, FLOOR)
kanna = actor(KANNA, 645, FLOOR)
haku = actor(HAKU, 675, FLOOR)
hayato = actor(HAYATO, 820, FLOOR)
hero = actor(CHASE, 860, FLOOR)
zen = actor(ZEN, 910, FLOOR)
lingling = actor(LINGLING, 1080, FLOOR)
sm.blind(False, 0, 0, 0, 0, SCENE_FADE_IN_MS)
sm.sendDelay(SCENE_FADE_IN_MS)
scene(HAYATO, "Another PULSAR creation!", True)
scene(HAYATO, "We should defeat it and move onward.")
scene(CHASE, "W-wait! WAIT!")
scene(CHASE, "Whaaa? How does it know Zen?")
scene(LINGLING, "Rowwwwr... Grr... Grawrooo")
scene(CHASE, "No way...")
scene(ZEN, "Lingling...")
scene(LINGLING, "Grr... Grawrooo...")
scene(ZEN, "Lingling! It's me, Zen. You recognize me, don't you?")
scene(HAYATO, "I hope we are not too late...")
scene(LINGLING, "Grr...")
scene(KANNA, "Her aura is very weak.")
scene(CHASE, "She says... she hopes you still recognize her without her stripes.")
scene(CHASE, "She says they tried to make her forget you...")
scene(ZEN, "(Sobs) I'm here, Lingling my old friend. Just like I promised. We're going to help you.")
sm.sendDelay(SCENE_BEAT_MS)

# she goes berserk: the scene closes and the fight begins
for obj in (jett, kanna, haku, hayato, hero, zen, lingling):
    sm.sendNpcController(obj, False)
sm.hideUser(False)
sm.lockInGameUI(False, True)
sm.teleportInField(450, FLOOR)
sm.chatScript("WARNING. Hyperspace Drive disabled. Entering a High Security sector.")
sm.chatScript("Lingling is going berserk. Defeat her immediately!")
sm.spawnMob(ALPHA_LINGLING, 1000, FLOOR, False)
clearMobs()

clearPage(TIGER_AND_DRAGON, TIGER_AND_DRAGON - 59699)
sm.startQuest(UNDYING_BOND)
sm.createQuestWithQRValue(SCENE_RECORD, "%d;%d" % (UNDYING_BOND, 867111037), False)  # the Case Diary can resume it
closeScene([], 867111037)
