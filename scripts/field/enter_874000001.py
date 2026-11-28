# Momijigaoka (874000001): "Later, at Momijigaoka" - the generals meet the player (65542 To Momijigaoka)
execfile("scripts/quest/_asura.py")

if sm.hasQuestCompleted(TO_MOMIJIGAOKA) or not sm.hasQuestCompleted(BACK_TO_MOMIJIGAOKA):
    sm.warp(MOMIJIGAOKA)
    sm.dispose()

sm.lockInGameUI(True, False)  # direction mode first, or the client never answers the delays (black screen)
sm.blind(True, 255, 0, 0, 0, 0)
# the map places no NPCs. The player spawns at x -2536 on ground y 32; Yukimori stands behind them, the generals
# ahead in a row (Shingen, Haruaki, Mouri, Kenshin), facing left toward the player.
GROUND = 32
npcs = [sm.sendNpcController(YUKIMORI, -2620, GROUND, False)]
for template, x in ((SHINGEN, -2430), (HARUAKI, -2360), (MOURI, -2290), (KENSHIN, -2220)):
    npcs.append(sm.sendNpcController(template, x, GROUND, True))
for npc in npcs:
    sm.showNpcSpecialActionByObjectId(npc, "summon", 0)
sm.sendDelay(1200)
sm.blind(False, 0, 0, 0, 0, 1000)
sm.sendDelay(1400)
sm.sendDelay(300)

me("This is Momijigaoka? It looks very different than I remember.")
say(HARUAKI, "That would be because we are preparing for a new war.")
me("A #rwar#k...? Is Zipangu in some kind of danger?")
say(KENSHIN, "#h0#! You've finally arrived! I was hoping a #btrustworthy#k ally would come to our aid in these uncertain times.")
say(SHINGEN, "Shh, #bhe'll#k hear you.")
say(KENSHIN, "Let him hear! It's no secret I find him suspicious. We should not have welcomed him into our ranks so hastily.")
say(SHINGEN, "His information was too valuable for us to ignore. If it weren't for #bhim#k, the coming war would have caught us unprepared.")
say(MOURI, "That's enough from both of you. Bickering in front of #h0# when they've only just arrived... How disgraceful.")
me("Who is this person Shingen and Kenshin are talking about?")
say(HARUAKI, "I suspect Princess Sakuno will fill you in on the details. Let's not keep her waiting.")

sm.startQuestNoCheck(TO_MOMIJIGAOKA)
sm.completeQuest(TO_MOMIJIGAOKA)
sm.blind(True, 255, 0, 0, 0, 600)
sm.sendDelay(900)
for npc in npcs:
    sm.sendNpcController(npc, False)
# the warp ends the scene (endSceneOnFieldLeave): unlocking first shows the UI over the black before the map fade
sm.warp(MOMIJIGAOKA)
sm.dispose()
