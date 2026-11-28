# 65541 [The Asura Crisis] Sacrifice's Reward - start (Yamanaka Yukimori): Haruaki asks for the player. The talk in
# Kamuna (enter_874000023) completes the quest (its end names no script).
execfile("scripts/quest/_asura.py")

say(YUKIMORI, "#h0#, Haruaki has requested your presence.", True)
me("Very well. Let's go.", YUKIMORI)
say(YUKIMORI, "...I was impressed, by the way.")
me("Excuse me?", YUKIMORI)
say(YUKIMORI, "I was impressed by your courage throughout the #rThe Asura Crisis#k, #h0#.")
say(YUKIMORI, "I'm not just saying that because of how well you fought in battle.")
say(YUKIMORI, "It takes a great deal of courage to defy your leader's own orders in order to protect them.")
say(YUKIMORI, "But that's precisely what you did, and I have nothing but admiration for you.")
say(YUKIMORI, "I, too, have a lifelong vendetta I would see complete even at the cost of my life, but...")
say(YUKIMORI, "Doing so would betray my master's faith in me.")
if not ask(YUKIMORI, "...Forgive me, I've distracted you for too long. Now please, Haruaki is waiting."):
    sm.dispose()
sm.startQuest(parentID)
sm.warp(KAMUNA_FINAL, 0)
sm.dispose()
