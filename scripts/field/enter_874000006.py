# Fort Asura (874000006), a scene map: Oda Nobunaga learns the Sengoku Warriors are marching and orders the second
# ritual. Plays once, straight after Sakuno's speech (enter_874000004), then returns the player to Sakuno's camp.
execfile("scripts/quest/_asura.py")

if not sm.hasQuestCompleted(THE_PRINCESSS_SPEECH) or sm.getQRValueByKey(ASURA_RECORD, "oda") == "1":
    sm.warp(SAKUNOS_CAMP)
    sm.dispose()

sm.lockInGameUI(True, False)  # direction mode first, or the client never answers the delays (black screen)
sm.blind(True, 255, 0, 0, 0, 0)
sm.hideUser(True)
# ground: y 145 from x -942 to 3454; the player arrives at x -413
mecha = sm.sendNpcController(ODA_MECHA_WARRIOR, -330, 145, False)
niwa = sm.sendNpcController(NIWA_NAGAHIDE, -190, 145, False)
walker = sm.sendNpcController(ODA_SPIRIT_WALKER, -60, 145, False)
nobunaga = sm.sendNpcController(ODA_NOBUNAGA, 160, 145, True)
for obj in (mecha, niwa, walker, nobunaga):
    sm.showNpcSpecialActionByObjectId(obj, "summon", 0)
sm.sendDelay(1200)
sm.blind(False, 0, 0, 0, 0, 1000)
caption("Oda Army Base of Operations: Fort Asura")
sm.sendDelay(2500)

say(NIWA_NAGAHIDE, "Nobunaga sir, we've received word the #bSengoku Warriors#k are marching this way.", True)
say(NIWA_NAGAHIDE, "We'll do what we can to bolster the fortress's defenses, but with the mana flow being as unstable as it is, we may be in for a long fight.")
say(ODA_NOBUNAGA, "#rNagahide#k... I trust you've finished preparations for the #rsecond ritual#k?")
say(NIWA_NAGAHIDE, "Yes, we've prepared an altar atop a cliff, where the flow of mana will be unimpeded.")
say(ODA_NOBUNAGA, "Bring me that Matsuyama girl again. Dispatch any pests that get in your way.")
say(ODA_NOBUNAGA, "This time I will complete the ritual, and finally #rsummon the Demon King#k.")
say(ODA_NOBUNAGA, "Men! The time we've all been waiting for is finally here!")
say(ODA_NOBUNAGA, "You know our great purpose--the reason we have had to quietly bide our time. But no longer!")
say(ODA_NOBUNAGA, "Today, we fight! Crush the enemy's defenses, break their spears, and burn their flag!")
say(ODA_NOBUNAGA, "Here at this fortress you need let nothing restrain your lust for battle!")

sm.setQuestEx(ASURA_RECORD, "oda", "1")
sm.blind(True, 255, 0, 0, 0, 600)
sm.sendDelay(900)
for obj in (mecha, niwa, walker, nobunaga):
    sm.sendNpcController(obj, False)
sm.hideUser(False)
# the warp ends the scene (endSceneOnFieldLeave): unlocking first shows the UI over the black before the map fade
sm.warp(SAKUNOS_CAMP)
sm.dispose()
