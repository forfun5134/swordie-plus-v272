# Mushroom Shrine (874000003): "The Mushroom Shrine, a Few Days Ago..." - the Oda take the Elements from Takeno
# Konoko while Kino watches (65519 An Elemental Problem). Then on to Asia's Abode.
execfile("scripts/quest/_asura.py")

if not sm.hasQuest(AN_ELEMENTAL_PROBLEM):
    sm.warp(MOMIJIGAOKA)
    sm.dispose()

sm.lockInGameUI(True, False)  # direction mode first, or the client never answers the delays (black screen)
sm.hideUser(True)
sm.blind(True, 255, 0, 0, 0, 0)
# the map places no NPCs. The player spawns at x 2155 above the ground at y -266 (x 1710 to 2520). The Mecha Warrior
# and two Spirit Walkers stand over the fallen Takeno; Kino faces them from the shrine side.
GROUND = -266
mecha = sm.sendNpcController(ODA_MECHA_WARRIOR, 1980, GROUND, False)
walkers = [sm.sendNpcController(ODA_SPIRIT_WALKER, x, GROUND, False) for x in (2110, 2240)]
kino = sm.sendNpcController(KINO_KONOKO, 2420, GROUND, True)
for npc in [mecha, kino] + walkers:
    sm.showNpcSpecialActionByObjectId(npc, "summon", 0)
sm.sendDelay(1200)
caption("The Mushroom Shrine, a Few Days Ago...")
sm.blind(False, 0, 0, 0, 0, 1000)
sm.sendDelay(2400)

say(KINO_KONOKO, "Takeno Konoko! Wake up!", True)
say(KINO_KONOKO, "You monsters! What do you intend to do with the power of the Elements?!")
say(ODA_MECHA_WARRIOR, "-Bzzt- #eTHAT IS NOT FOR YOU TO KNOW.#n -Bzzt-")
say(ODA_MECHA_WARRIOR, "-Bzzt- #eYOUR LIFE HAS BEEN SPARED. WHEN OUR MASTER RETURNS, YOU WILL SHOW THE PROPER RESPECT.#n -Bzzt-")
say(ODA_MECHA_WARRIOR, "-Bzzt- #eMISSION ACCOMPLISHED. MOVE OUT.#n -Bzzt-")
for npc in [mecha] + walkers:
    sm.sendNpcController(npc, False)
sm.sendDelay(1500)

sm.blind(True, 255, 0, 0, 0, 600)
sm.sendDelay(900)
sm.sendNpcController(kino, False)
sm.hideUser(False)
# the warp ends the scene (endSceneOnFieldLeave): unlocking first shows the UI over the black before the map fade
sm.warp(KAMUNA_SCENE)
sm.dispose()
