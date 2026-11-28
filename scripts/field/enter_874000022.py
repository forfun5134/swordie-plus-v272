# Momijigaoka palace at night (874000022), a scene map: Haruaki finds Sakuno lost in thought, then Mitsuhide pays
# her a visit and she lets him go, for now. Completes 65540 A Secret Promise (its end names no script).
execfile("scripts/quest/_asura.py")

if not sm.hasQuest(A_SECRET_PROMISE):
    sm.warp(SAKUNOS_CAMP)
    sm.dispose()

GROUND = 187  # x -689 to 2283; the moonlit window is east of the spawn (x 93)
scene_open()
haruaki, sakuno = scene_npcs((HARUAKI, -250, GROUND, False), (SAKUNO, 200, GROUND, False))
scene_reveal()

say(HARUAKI, "Your Highness... Princess Sakuno.", True)
say(SAKUNO, "...!")
say(HARUAKI, "You seem lost in thought.")
say(SAKUNO, "I'm sorry, Haruaki. I was just thinking about the past.")
say(SAKUNO, "Just as we love our homeland, the people of this world love theirs.")
say(SAKUNO, "Our enemy is out there somewhere, scheming up a plan that would place Maple World in peril.")
say(SAKUNO, "Whatever happens, we must prevent that.")
say(HARUAKI, "When the very last Oda soldier falls... Then and only then can we return our focus to #bfinding a way home#k.")
say(HARUAKI, "Princess, there are stories of a #bpower#k that allows one to move space, time, and even other dimensions.")
say(HARUAKI, "Perhaps that is why we are here. To find that #bpower#k and use it to return home...")
say(SAKUNO, "Please inform me when our enemies have been located.")

# later that night
sm.blind(True, 255, 0, 0, 0, 600)
sm.sendDelay(900)
sm.sendNpcController(haruaki, False)
sm.sendNpcController(sakuno, False)
sakuno, mitsuhide = scene_npcs((SAKUNO, 200, GROUND, False), (MITSUHIDE, 700, GROUND, True))
sm.blind(False, 0, 0, 0, 0, 800)
sm.sendDelay(1200)

say(MITSUHIDE, "So you managed to survive, Matsuyama Sakuno.", True)
say(SAKUNO, "What a coincidence. I was just thinking about you, Mitsuhide.")
say(SAKUNO, "More specifically, about the promise we spoke of...")
say(MITSUHIDE, "I'm afraid I disappointed you in that matter.")
say(SAKUNO, "I am certain you did all you could, Mitsuhide.")
say(SAKUNO, "After all, who among the #bSengoku Warriors#k could oppose #h0# besides you, Mitsuhide?")
say(MITSUHIDE, "Am I forgiven for kidnapping you, and annihilating your clan?")
say(SAKUNO, "No. Someday, you will pay for that with your life.")
say(MITSUHIDE, "You say that so calmly.")
say(SAKUNO, "Tell me. Why did you risk your life by returning to this place?")
say(MITSUHIDE, "No special purpose, Your Highness. I was only curious as to whether you survived.")
say(MITSUHIDE, "There's no one like a noble ruler to catch a tyrant.")
say(MITSUHIDE, "Until the day you risk your life once more in battle with #rOda Nobunaga#k, I hope you'll stay safe.")
say(SAKUNO, "...I am grateful for the information and aid you provided us recently.")
say(SAKUNO, "For that reason, I will order my forces not to pursue you, Mitsuhide. You are free to do as you please.")
say(SAKUNO, "You are free to use whomever you choose, and sow chaos as is your wont, because we are both enemies of the Oda.")
say(SAKUNO, "But someday when our war with the Oda is over, I will seek you out.")
say(SAKUNO, "And on that day, I will take your head to avenge my clan.")
say(MITSUHIDE, "Heh. I'll be waiting, Princess.")

sm.completeQuest(A_SECRET_PROMISE)  # Yukimori's Sacrifice's Reward (q65541s) follows
scene_close([sakuno, mitsuhide], SAKUNOS_CAMP)
sm.dispose()
