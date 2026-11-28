# 65524 [The Asura Crisis] An Unexpected Conversation - start (Princess Sakuno): she asks to see the player in her
# chambers. The talk there is enter_874000051, which completes the quest (its end names no script).
execfile("scripts/quest/_asura.py")

me("Why have you summoned me princess? Do you have a mission for me?", SAKUNO, True)
say(SAKUNO, "Nothing like that... I simply wanted to see your face, #h0#.")
say(SAKUNO, "I'm sorry to take up your time, but there's something I want to tell you... Can I see you in my chambers?")
sm.startQuest(parentID)
sm.warp(SAKUNOS_CHAMBERS, 0)
sm.dispose()
