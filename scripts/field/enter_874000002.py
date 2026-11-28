# Momijigaoka (874000002), the cherry grove: Princess Sakuno confides in the player (65518 Heavy is the Head)
execfile("scripts/quest/_asura.py")

if not sm.hasQuest(HEAVY_IS_THE_HEAD):
    sm.warp(SAKUNOS_CAMP)
    sm.dispose()

sm.lockInGameUI(True, False)  # direction mode first, or the client never answers the delays (black screen)
sm.blind(True, 255, 0, 0, 0, 0)
# the map places no NPCs. The player spawns at x 2248 and lands on the ground at y 35; Sakuno waits a little to the
# right, facing left toward them.
GROUND = 35
sakuno = sm.sendNpcController(SAKUNO, 2420, GROUND, True)
sm.showNpcSpecialActionByObjectId(sakuno, "summon", 0)
sm.sendDelay(1200)
sm.blind(False, 0, 0, 0, 0, 1000)
sm.sendDelay(1400)
sm.forcedMove(False, 80)
sm.sendDelay(600)

me("Princess, is something wrong?", SAKUNO)
say(SAKUNO, "#h0#.")
say(SAKUNO, "#h0#... To be honest, I'm worried.")
me("About what?", SAKUNO)
say(SAKUNO, "Our generals are eager to attack Oda's base...")
say(SAKUNO, "But I'm hesitant to send our forces into #rFort Asura#k blind. Who knows what kind of traps await us, or the strength of Oda's forces?")
me("I understand, Your Highness. There are risks in attacking first, but the element of surprise is a powerful thing.", SAKUNO)
say(SAKUNO, "I just want to avoid any unnecessary #bsacrifices#k. My people are my responsibility.")
say(SAKUNO, "I want to bring everyone back safely to our own world...")
say(SAKUNO, "I question whether I've been leading everyone down the right path.")
me("Princess Sakuno, you've been a source of strength and guidance to your people ever since arriving in Maple World.", SAKUNO)
me("I have no doubt you'll continue to lead them wisely.", SAKUNO)
say(SAKUNO, "Thank you, #h0#. Your kind words are a source of great comfort.")
say(SAKUNO, "In any case, you should get some rest until I decide on a course of action.")

sm.completeQuest(HEAVY_IS_THE_HEAD)
sm.blind(True, 255, 0, 0, 0, 600)
sm.sendDelay(900)
sm.sendNpcController(sakuno, False)
# the warp ends the scene (endSceneOnFieldLeave): unlocking first shows the UI over the black before the map fade
sm.warp(SAKUNOS_CAMP)
sm.dispose()
