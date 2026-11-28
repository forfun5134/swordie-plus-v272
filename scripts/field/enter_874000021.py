# Near Momijigaoka (874000021), a scene map: Sakuno's memory of the night before she left for Fort Asura, when she
# asked Kengo to keep the generals from stopping her (65540 A Secret Promise). Then the palace (874000022).
execfile("scripts/quest/_asura.py")

if not sm.hasQuest(A_SECRET_PROMISE):
    sm.warp(SAKUNOS_CAMP)
    sm.dispose()

GROUND = 392  # x -810 to -140, under the cherry tree by the bridge
scene_open()
objs = scene_npcs((KENGO, -560, GROUND, False), (SAKUNO, -400, GROUND, True))
scene_reveal()

say(SAKUNO, "Ah, Kengo, you came. I've called you here at this late hour to request an important favor...", True)
say(KENGO, "That hairy barbarian is already suspicious of me...")
say(KENGO, "If he hears I had a private audience with the princess, he'll surely fly into a jealous rage.")
say(SAKUNO, "I have a request, and you're the only one who can help me.")
say(KENGO, "Why me, when you have capable generals in your service?")
say(SAKUNO, "That is precisely why I cannot ask them.")
say(SAKUNO, "I cannot risk the lives of those whom my people's safety depends on.")
say(SAKUNO, "Tomorrow, I will depart for #rFort Asura#k. Alone.")
say(KENGO, "...What are you talking about?")
say(SAKUNO, "I am the #bonly one#k whose mana is strong enough to face #rOda Nobunaga#k in battle and put an end to his #rDemon King ritual#k.")
say(SAKUNO, "Too much blood has already been spilled. The only way to end this war for good... is for me to face him.")
say(SAKUNO, "While our troops do battle with the Oda army, I will cut off the head of the snake.")
say(KENGO, "So... You want me to prevent them from interfering.")
say(SAKUNO, "Many lives have been lost in this land in the name of my safety.")
say(SAKUNO, "I will not allow history to repeat itself.")
say(KENGO, "Do you really believe you can stop him? #rOda Nobunaga#k is not an opponent you should take lightly.")
say(SAKUNO, "...I have already made myself clear. Now promise me. Promise me you will not allow anyone to stop me, no matter what happens.")
say(SAKUNO, "Promise that you will stop those who would put my life before the lives of my people.")
say(KENGO, "And why exactly should I do as you've asked?")
say(SAKUNO, "Because you want what we all want. To finally #bput an end to this war#k.")

scene_close(objs, PALACE_NIGHT)
sm.dispose()
