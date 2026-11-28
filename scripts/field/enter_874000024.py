# Kamuna (874000024): "Asia's Abode, Kamuna" - Asia tells Kino to seek out the player (65519 An Elemental Problem)
execfile("scripts/quest/_asura.py")

if not sm.hasQuest(AN_ELEMENTAL_PROBLEM):
    sm.warp(MOMIJIGAOKA)
    sm.dispose()

sm.lockInGameUI(True, False)  # direction mode first, or the client never answers the delays (black screen)
sm.hideUser(True)
sm.blind(True, 255, 0, 0, 0, 0)
sm.sendDelay(1200)
caption("Asia's Abode, Kamuna")
sm.blind(False, 0, 0, 0, 0, 1000)
sm.sendDelay(2400)

say(ASIA, "I can sense it. The great darkness that looms over #bMushroom Shrine#k... perhaps all of Zipangu, closes around us all.", True)
say(KINO_KONOKO, "Villains have ripped #bthe power of the Elements#k from Takeno's body...")
say(KINO_KONOKO, "If they're allowed to escape with it, my sister and Zipangu are doomed. Can you stop them?")
say(ASIA, "Without the power of the Elements to sustain Zipangu, it takes all of my strength just to protect this land from darkness...")
say(ASIA, "But perhaps if we called the #bGuardian of the Five Elements#k...")
say(KINO_KONOKO, "Do you mean #h0#?")
say(ASIA, "Chances are, they are rallying with the #bSengoku Warriors#k to prepare for the #bupcoming war#k.")
say(ASIA, "Seek out their aid...")

sm.blind(True, 255, 0, 0, 0, 600)
sm.sendDelay(900)
sm.hideUser(False)
# the warp ends the scene (endSceneOnFieldLeave): unlocking first shows the UI over the black before the map fade
sm.warp(SAKUNOS_CAMP)
sm.dispose()
